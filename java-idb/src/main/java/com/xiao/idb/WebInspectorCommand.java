package com.xiao.idb;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xiao.ios.webinspector.*;
import picocli.CommandLine;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;

@CommandLine.Command(name = "webinspector", mixinStandardHelpOptions = true,
        description = "Inspect WebKit pages, automate Safari, or run a loopback CDP proxy.")
public class WebInspectorCommand implements Runnable {
    private static final Gson JSON = new Gson();

    @CommandLine.Option(names = {"-u", "--udid"}, required = true, scope = CommandLine.ScopeType.INHERIT,
            description = "Explicit device UDID (no implicit first-device selection).")
    private String udid;

    @CommandLine.Option(names = "--timeout", defaultValue = "15", scope = CommandLine.ScopeType.INHERIT,
            description = "Timeout per protocol operation in seconds, up to 300.")
    private double timeoutSeconds;

    @CommandLine.Spec
    private CommandLine.Model.CommandSpec spec;

    @Override
    public void run() {
        spec.commandLine().usage(spec.commandLine().getOut());
    }

    protected WebInspector openInspector() throws Exception {
        if (!Double.isFinite(timeoutSeconds) || timeoutSeconds < 0.001 || timeoutSeconds > 300) {
            throw new CommandLine.ParameterException(spec.commandLine(), "--timeout must be 0.001..300 seconds");
        }
        return WebInspector.open(udid, Duration.ofMillis((long) (timeoutSeconds * 1000)));
    }

    @CommandLine.Command(name = "apps", mixinStandardHelpOptions = true, description = "List connected inspectable applications.")
    public void apps() throws Exception {
        try (WebInspector inspector = openInspector()) {
            print(inspector.applications());
        }
    }

    @CommandLine.Command(name = "pages", mixinStandardHelpOptions = true, description = "List pages and their app-ID:page-ID targets.")
    public void pages() throws Exception {
        try (WebInspector inspector = openInspector()) {
            print(inspector.targets().stream().map(target -> {
                JsonObject item = JSON.toJsonTree(target).getAsJsonObject();
                item.addProperty("targetId", target.id());
                return item;
            }).toList());
        }
    }

    @CommandLine.Command(name = "eval", mixinStandardHelpOptions = true, description = "Evaluate JavaScript on an existing target.")
    public void evaluate(@CommandLine.Parameters(index = "0", paramLabel = "TARGET") String target,
                         @CommandLine.Parameters(index = "1", paramLabel = "EXPRESSION") String expression) throws Exception {
        try (WebInspector inspector = openInspector(); InspectorSession session = inspector.inspect(target)) {
            print(session.evaluate(expression, true));
        }
    }

    @CommandLine.Command(name = "protocol", mixinStandardHelpOptions = true, description = "Send a native WebKit protocol command (not CDP).")
    public void protocol(@CommandLine.Parameters(index = "0", paramLabel = "TARGET") String target,
                         @CommandLine.Parameters(index = "1", paramLabel = "METHOD") String method,
                         @CommandLine.Parameters(index = "2", arity = "0..1", defaultValue = "{}", paramLabel = "PARAMS_JSON") String params) throws Exception {
        JsonObject parameters = JsonParser.parseString(params).getAsJsonObject();
        try (WebInspector inspector = openInspector(); InspectorSession session = inspector.inspect(target)) {
            print(session.command(method, parameters));
        }
    }

    @CommandLine.Command(name = "events", mixinStandardHelpOptions = true, description = "Read native WebKit events for a bounded duration.")
    public void events(@CommandLine.Parameters(index = "0", paramLabel = "TARGET") String target,
                       @CommandLine.Option(names = "--seconds", defaultValue = "10") int seconds,
                       @CommandLine.Option(names = "--enable", split = ",", defaultValue = "Runtime,Console",
                               description = "Comma-separated WebKit domains to enable.") List<String> domains) throws Exception {
        if (seconds < 1 || seconds > 86400) throw new CommandLine.ParameterException(spec.commandLine(), "--seconds must be 1..86400");
        try (WebInspector inspector = openInspector(); InspectorSession session = inspector.inspect(target)) {
            for (String domain : domains) session.command(domain + ".enable");
            long end = System.nanoTime() + Duration.ofSeconds(seconds).toNanos();
            while (System.nanoTime() < end) {
                JsonObject event = session.pollEvent(Duration.ofNanos(Math.max(0,
                        Math.min(Duration.ofSeconds(1).toNanos(), end - System.nanoTime()))));
                if (event != null) print(event);
            }
        }
    }

    @CommandLine.Command(name = "automation", mixinStandardHelpOptions = true,
            description = "Open a temporary Safari tab, navigate, optionally click/type, and execute JavaScript.")
    public void automation(@CommandLine.Parameters(index = "0", paramLabel = "URL") String url,
                           @CommandLine.Option(names = "--bundle", defaultValue = "com.apple.mobilesafari") String bundle,
                           @CommandLine.Option(names = "--script", defaultValue = "return document.title;") String script,
                           @CommandLine.Option(names = "--click", description = "CSS selector to click.") String click,
                           @CommandLine.Option(names = "--type", description = "CSS selector of a text input.") String type,
                           @CommandLine.Option(names = "--text", description = "Text to enter with --type.") String text) throws Exception {
        if ((type == null) != (text == null)) throw new CommandLine.ParameterException(spec.commandLine(), "--type and --text must be supplied together");
        try (WebInspector inspector = openInspector(); AutomationSession session = inspector.automation(bundle)) {
            session.navigate(url);
            if (click != null) session.findElement(AutomationSession.By.CSS, click).click();
            if (type != null) session.findElement(AutomationSession.By.CSS, type).sendKeys(text);
            print(session.executeScript(script));
        }
    }

    @CommandLine.Command(name = "proxy", mixinStandardHelpOptions = true,
            description = "Run a foreground loopback-only HTTP/CDP/native-WebKit WebSocket proxy.")
    public void proxy(@CommandLine.Option(names = "--port", defaultValue = "9222") int port) throws Exception {
        if (port < 0 || port > 65535) throw new CommandLine.ParameterException(spec.commandLine(), "--port must be 0..65535");
        try (WebInspector inspector = openInspector(); WebInspectorProxy proxy = new WebInspectorProxy(inspector, port)) {
            CountDownLatch stopped = new CountDownLatch(1);
            Thread shutdown = new Thread(() -> {
                try {
                    proxy.close();
                    inspector.close();
                } catch (IOException error) {
                    spec.commandLine().getErr().println("WebInspector shutdown failed: " + error.getMessage());
                } finally {
                    stopped.countDown();
                }
            }, "webinspector-shutdown");
            Runtime.getRuntime().addShutdownHook(shutdown);
            spec.commandLine().getOut().println("WebInspector proxy: " + proxy.uri() + "/json/list (Ctrl-C to stop)");
            spec.commandLine().getOut().flush();
            try {
                while (!stopped.await(1, java.util.concurrent.TimeUnit.SECONDS)) inspector.applications();
            } finally {
                try {
                    Runtime.getRuntime().removeShutdownHook(shutdown);
                } catch (IllegalStateException shuttingDown) {
                    shutdown.join();
                }
            }
        }
    }

    private void print(Object value) {
        spec.commandLine().getOut().println(JSON.toJson(value));
        spec.commandLine().getOut().flush();
    }
}
