package com.xiao.ios.webinspector;

import com.dd.plist.*;
import com.google.gson.*;
import com.xiao.ios.lockdown.lockdownService.webinspector.WebInspectorTransport;

import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class ScriptedInspectorTransport implements WebInspectorTransport {
    static final String APP_A = "PID:101";
    static final String APP_B = "PID:202";
    private static final NSDictionary END = new NSDictionary();
    private final BlockingQueue<NSDictionary> input = new LinkedBlockingQueue<>();
    final List<NSDictionary> sent = new CopyOnWriteArrayList<>();
    final BlockingQueue<Command> commands = new LinkedBlockingQueue<>();
    final Map<String, List<NSDictionary>> pages = new ConcurrentHashMap<>();
    final Map<String, String> sessionApps = new ConcurrentHashMap<>();
    final AtomicBoolean closed = new AtomicBoolean();
    volatile Consumer<Command> respond = this::defaultResponse;
    volatile boolean rejectOuter;
    volatile boolean reportApplications = true;
    volatile boolean automationAvailable = true;
    volatile boolean workerFirst;
    private volatile NSDictionary automationPage;

    record Command(String session, JsonObject outer, JsonObject inner, String target) {
        String method() { return inner.get("method").getAsString(); }
        JsonObject parameters() { return inner.getAsJsonObject("params"); }
    }

    ScriptedInspectorTransport() {
        pages.put(APP_A, List.of(page(1, "WIRTypeWebPage")));
        pages.put(APP_B, List.of(page(1, "WIRTypeWebPage")));
    }

    @Override public void send(NSDictionary message) throws IOException {
        if (closed.get()) throw new EOFException("Scripted device closed");
        sent.add(message);
        String selector = message.get("__selector").toString();
        NSDictionary argument = (NSDictionary) message.get("__argument");
        switch (selector) {
            case "_rpc_reportIdentifier:" -> emit("_rpc_reportCurrentState:",
                    dict("WIRAutomationAvailabilityKey", automationAvailable
                            ? "WIRAutomationAvailabilityAvailable" : "WIRAutomationAvailabilityNotAvailable"));
            case "_rpc_getConnectedApplications:" -> {
                if (reportApplications) {
                    NSDictionary apps = dict(APP_A, app(APP_A));
                    apps.put(APP_B, app(APP_B));
                    emit("_rpc_reportConnectedApplicationList:", dict("WIRApplicationDictionaryKey", apps));
                }
            }
            case "_rpc_forwardGetListing:" -> listing(argument.get("WIRApplicationIdentifierKey").toString());
            case "_rpc_forwardAutomationSessionRequest:" -> {
                NSDictionary page = page(77, "WIRTypeAutomation");
                page.put("WIRSessionIdentifierKey", argument.get("WIRSessionIdentifierKey"));
                automationPage = page;
                listing(APP_A);
            }
            case "_rpc_forwardSocketSetup:" -> {
                String session = argument.get("WIRSenderKey").toString();
                String app = argument.get("WIRApplicationIdentifierKey").toString();
                sessionApps.put(session, app);
                int page = ((NSNumber) argument.get("WIRPageIdentifierKey")).intValue();
                if (page == 77) {
                    automationPage.put("WIRConnectionIdentifierKey", "paired");
                    listing(APP_A);
                } else if (!pages.get(app).getFirst().get("WIRTypeKey").toString().equals("WIRTypeJavaScript")) {
                    if (workerFirst) event(session, json("{\"method\":\"Target.targetCreated\",\"params\":{\"targetInfo\":{\"targetId\":\"worker\",\"type\":\"worker\"}}}"));
                    event(session, json("{\"method\":\"Target.targetCreated\",\"params\":{\"targetInfo\":{\"targetId\":\"target-" + app + "\",\"type\":\"page\"}}}"));
                }
            }
            case "_rpc_forwardSocketData:" -> {
                if (!(argument.get("WIRSocketDataKey") instanceof NSData bytes)) throw new AssertionError("JSON must be NSData");
                String session = argument.get("WIRSenderKey").toString();
                if (!session.equals(argument.get("WIRSessionIdentifierKey").toString())) throw new AssertionError("Session/sender mismatch");
                JsonObject outer = json(new String(bytes.bytes(), StandardCharsets.UTF_8));
                boolean wrapped = outer.get("method").getAsString().equals("Target.sendMessageToTarget");
                JsonObject inner = wrapped ? json(outer.getAsJsonObject("params").get("message").getAsString()) : outer;
                String target = wrapped ? outer.getAsJsonObject("params").get("targetId").getAsString() : null;
                Command command = new Command(session, outer, inner, target);
                commands.add(command);
                if (wrapped) {
                    JsonObject ack = new JsonObject();
                    ack.add("id", outer.get("id"));
                    ack.add(rejectOuter ? "error" : "result", rejectOuter ? json("{\"code\":-32001,\"message\":\"socket rejected\"}") : new JsonObject());
                    event(session, ack);
                    if (rejectOuter) return;
                }
                respond.accept(command);
            }
            default -> { }
        }
    }

    void defaultResponse(Command command) {
        JsonObject result = switch (command.method()) {
            case "Runtime.evaluate" -> json("{\"result\":{\"type\":\"number\",\"value\":2},\"wasThrown\":false}");
            case "Runtime.getProperties" -> json("{\"properties\":[{\"name\":\"x\",\"value\":{\"type\":\"number\",\"value\":2}}]}");
            case "Page.getResourceTree" -> json("{\"frameTree\":{\"frame\":{\"id\":\"frame-1\",\"url\":\"https://example.test/\"}}}");
            case "Automation.createBrowsingContext" -> json("{\"handle\":\"owned-window\"}");
            case "Automation.getBrowsingContexts" -> json("{\"contexts\":[{\"handle\":\"owned-window\"}]}");
            case "Automation.evaluateJavaScriptFunction" -> json("{\"result\":\"null\"}");
            default -> new JsonObject();
        };
        reply(command, result);
    }

    void reply(Command command, JsonObject result) {
        JsonObject reply = new JsonObject();
        reply.add("id", command.inner.get("id"));
        reply.add("result", result);
        if (command.target == null) event(command.session, reply);
        else {
            JsonObject parameters = new JsonObject();
            parameters.addProperty("targetId", command.target);
            parameters.addProperty("message", reply.toString());
            JsonObject envelope = new JsonObject();
            envelope.addProperty("method", "Target.dispatchMessageFromTarget");
            envelope.add("params", parameters);
            event(command.session, envelope);
        }
    }

    void event(String session, JsonObject data) {
        NSDictionary args = dict("WIRDestinationKey", session);
        args.put("WIRMessageDataKey", new NSData(data.toString().getBytes(StandardCharsets.UTF_8)));
        emit("_rpc_applicationSentData:", args);
    }

    void emit(String selector, NSDictionary arguments) {
        NSDictionary message = dict("__selector", selector);
        message.put("__argument", arguments);
        input.add(message);
    }

    void listing(String app) {
        NSDictionary listing = new NSDictionary();
        for (NSDictionary page : pages.getOrDefault(app, List.of())) listing.put(page.get("WIRPageIdentifierKey").toString(), page);
        if (APP_A.equals(app) && automationPage != null) listing.put("77", automationPage);
        NSDictionary arguments = dict("WIRApplicationIdentifierKey", app);
        arguments.put("WIRListingKey", listing);
        emit("_rpc_applicationSentListing:", arguments);
    }

    static NSDictionary app(String id) {
        NSDictionary app = dict("WIRApplicationIdentifierKey", id);
        app.put("WIRApplicationBundleIdentifierKey", APP_A.equals(id) ? "com.apple.mobilesafari" : "test.app");
        app.put("WIRApplicationNameKey", APP_A.equals(id) ? "Safari" : "Other");
        app.put("WIRAutomationAvailabilityKey", "WIRAutomationAvailabilityAvailable");
        return app;
    }

    static NSDictionary page(int id, String type) {
        NSDictionary page = dict("WIRPageIdentifierKey", id);
        page.put("WIRTypeKey", type);
        return page;
    }

    static NSDictionary dict(String key, Object value) {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put(key, value);
        return dictionary;
    }

    static JsonObject json(String value) {
        return JsonParser.parseString(value).getAsJsonObject();
    }

    Command nextCommand() throws InterruptedException {
        Command result = commands.poll(2, TimeUnit.SECONDS);
        if (result == null) throw new AssertionError("Expected a device command");
        return result;
    }

    @Override public NSDictionary receive() throws IOException {
        try {
            NSDictionary value = input.take();
            if (value == END) throw new EOFException("Scripted device EOF");
            return value;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IOException("Scripted read interrupted", error);
        }
    }

    void disconnect() { input.add(END); }

    @Override public void close() {
        closed.set(true);
        input.add(END);
    }
}
