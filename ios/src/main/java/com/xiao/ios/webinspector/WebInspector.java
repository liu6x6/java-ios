package com.xiao.ios.webinspector;

import com.dd.plist.*;
import com.google.gson.*;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.webinspector.WebInspectorTransport;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/** One connection to webinspectord, with independently routed page sessions. */
public final class WebInspector implements Closeable {
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(15);
    private static final Logger logger = LoggerFactory.getLogger(WebInspector.class);
    private final WebInspectorTransport transport;
    private final Duration timeout;
    private final String connectionId = UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicLong identifiers = new AtomicLong();
    private final Object state = new Object();
    private final Map<String, Target.Application> applications = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Target.Page>> pages = new HashMap<>();
    private final Map<String, ProtocolSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, ProtocolSession> owners = new ConcurrentHashMap<>();
    private volatile IOException failure;
    private boolean applicationListReceived;
    private String automationAvailability = "";
    private Thread reader;

    private WebInspector(WebInspectorTransport transport, Duration timeout) {
        this.transport = Objects.requireNonNull(transport);
        WebInspectorTransport.timeoutMillis(timeout);
        this.timeout = timeout;
    }

    public static WebInspector open(String udid) throws IOException, LockdownException, DeviceScreenLockException {
        return open(udid, DEFAULT_TIMEOUT);
    }

    public static WebInspector open(String udid, Duration timeout) throws IOException, LockdownException, DeviceScreenLockException {
        Objects.requireNonNull(udid, "Specify a device UDID");
        if (udid.isBlank()) throw new IllegalArgumentException("Specify a device UDID");
        int millis = WebInspectorTransport.timeoutMillis(timeout);
        MuxdDeviceInfos device;
        try (MuxdClient discovery = MuxdDeviceClientFactory.create(udid, "WebInspector-discovery")) {
            discovery.getUsbmuxdStream().getSocket().setSoTimeout(millis);
            device = discovery.listDevice().stream().filter(candidate -> udid.equalsIgnoreCase(candidate.getUDID()))
                    .findFirst().orElse(null);
        } catch (IllegalStateException error) {
            throw new IOException("Cannot discover WebInspector device " + udid, error);
        }
        if (device == null) throw new IOException("Device not found: " + udid);
        return open(WebInspectorTransport.open(device, timeout), timeout);
    }

    public static WebInspector open(RsdDevice device) throws IOException, LockdownException, DeviceScreenLockException {
        if (device.trustedRsd == null) throw new IOException("The device's trusted RSD tunnel is not ready");
        Integer port = device.trustedRsd.getServicePort(WebInspectorTransport.RSD_SERVICE_NAME);
        if (port == null || port <= 0) throw new IOException("RSD does not advertise " + WebInspectorTransport.RSD_SERVICE_NAME);
        return open(WebInspectorTransport.remote(RSDClient.createRSDLockdownStream(
                device.deviceUDID, device.tunnelAddress, port, "WebInspector", true)), DEFAULT_TIMEOUT);
    }

    public static WebInspector open(WebInspectorTransport transport, Duration timeout) throws IOException {
        Objects.requireNonNull(transport);
        WebInspector inspector = null;
        try {
            inspector = new WebInspector(transport, timeout);
            inspector.connect();
            return inspector;
        } catch (IOException | RuntimeException error) {
            try {
                if (inspector == null) transport.close();
                else inspector.close();
            } catch (IOException closeError) {
                error.addSuppressed(closeError);
            }
            throw error;
        }
    }

    private synchronized void connect() throws IOException {
        ensureOpen();
        if (reader != null) return;
        reader = Thread.ofVirtual().name("webinspector-receive").start(this::receiveLoop);
        send("_rpc_reportIdentifier:", new NSDictionary());
        send("_rpc_getConnectedApplications:", new NSDictionary());
        waitFor(() -> applicationListReceived ? Boolean.TRUE : null, "application list (enable Safari > Advanced > Web Inspector)");
        waitFor(() -> pages.keySet().containsAll(applications.keySet()) ? Boolean.TRUE : null, "initial page listings");
    }

    public Duration timeout() {
        return timeout;
    }

    public List<Target.Application> applications() throws IOException {
        ensureOpen();
        synchronized (state) {
            return List.copyOf(applications.values());
        }
    }

    public List<Target> targets() throws IOException {
        ensureOpen();
        synchronized (state) {
            List<Target> result = new ArrayList<>();
            applications.forEach((id, app) -> pages.getOrDefault(id, Map.of()).values()
                    .forEach(page -> result.add(new Target(app, page))));
            return List.copyOf(result);
        }
    }

    public Target target(String id) throws IOException {
        return targets().stream().filter(target -> target.id().equals(id)).findFirst()
                .orElseThrow(() -> new WebInspectorException("Unknown target: " + id + " (use app-ID:page-ID from targets)"));
    }

    public Target.Application launch(String bundleId) throws IOException {
        send("_rpc_requestApplicationLaunch:", dict("WIRApplicationBundleIdentifierKey", bundleId));
        return waitFor(() -> applications.values().stream().filter(app -> app.bundleId().equals(bundleId))
                .findFirst().orElse(null), "application " + bundleId);
    }

    public InspectorSession inspect(String targetId) throws IOException {
        Target target = target(targetId);
        if (target.page().isAutomation()) throw new WebInspectorException("Use automation() for an automation target");
        if (!target.page().connectionId().isEmpty() && !target.page().connectionId().equals(connectionId)) {
            throw new WebInspectorException("Target is held by another debugger; detach it first");
        }
        InspectorSession session = new InspectorSession(this, target);
        register(session);
        try {
            setup(session, false);
            session.initialize();
            return session;
        } catch (IOException | RuntimeException error) {
            closeFailedSession(session, error);
            throw error;
        }
    }

    public AutomationSession automation(String bundleId) throws IOException {
        synchronized (state) {
            if ("WIRAutomationAvailabilityNotAvailable".equals(automationAvailability)) {
                throw new WebInspectorException("Enable Safari > Advanced > Remote Automation on the device");
            }
        }
        Target.Application app = applications().stream().filter(value -> value.bundleId().equals(bundleId))
                .findFirst().orElse(null);
        if (app == null) app = launch(bundleId);
        if ("WIRAutomationAvailabilityNotAvailable".equals(app.automationAvailability())) {
            throw new WebInspectorException("Remote Automation is unavailable for " + bundleId);
        }
        String sessionId = UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        NSDictionary args = dict("WIRApplicationIdentifierKey", app.id());
        args.put("WIRSessionIdentifierKey", sessionId);
        NSDictionary capabilities = dict("org.webkit.webdriver.webrtc.allow-insecure-media-capture", true);
        capabilities.put("org.webkit.webdriver.webrtc.suppress-ice-candidate-filtering", false);
        args.put("WIRSessionCapabilitiesKey", capabilities);
        send("_rpc_forwardAutomationSessionRequest:", args);
        final Target.Application selected = app;
        send("_rpc_forwardGetListing:", dict("WIRApplicationIdentifierKey", app.id()));
        Target.Page page = waitFor(() -> pages.getOrDefault(selected.id(), Map.of()).values().stream()
                .filter(value -> value.isAutomation() && value.automationSessionId().equals(sessionId))
                .findFirst().orElse(null), "automation session; enable Remote Automation and close other automation clients");
        AutomationSession session = new AutomationSession(this, new Target(app, page), sessionId);
        register(session);
        try {
            setup(session, false);
            send("_rpc_forwardGetListing:", dict("WIRApplicationIdentifierKey", app.id()));
            waitFor(() -> {
                Target.Page current = pages.getOrDefault(selected.id(), Map.of()).get(page.id());
                return current != null && !current.automationConnectionId().isEmpty() ? current : null;
            }, "automation pairing");
            session.start();
            return session;
        } catch (IOException | RuntimeException error) {
            closeFailedSession(session, error);
            throw error;
        }
    }

    private static void closeFailedSession(ProtocolSession session, Throwable error) {
        try {
            session.close();
        } catch (IOException closeError) {
            error.addSuppressed(closeError);
        }
    }

    private void register(ProtocolSession session) throws IOException {
        ensureOpen();
        if (owners.putIfAbsent(session.target.id(), session) != null) throw new WebInspectorException("Target already has a local session");
        sessions.put(session.id, session);
        if (closed.get()) {
            release(session);
            throw new IOException("WebInspector is closed", failure);
        }
    }

    private void setup(ProtocolSession session, boolean pause) throws IOException {
        NSDictionary args = socketArgs(session);
        args.put("WIRMessageDataTypeChunkSupportedKey", 0);
        args.put("WIRAutomaticallyPause", pause);
        send("_rpc_forwardSocketSetup:", args);
    }

    private NSDictionary socketArgs(ProtocolSession session) {
        NSDictionary args = dict("WIRApplicationIdentifierKey", session.target.application().id());
        args.put("WIRPageIdentifierKey", session.target.page().id());
        args.put("WIRSenderKey", session.id);
        return args;
    }

    void socketSend(ProtocolSession session, JsonObject message) throws IOException {
        NSDictionary args = socketArgs(session);
        args.put("WIRSessionIdentifierKey", session.id);
        args.put("WIRSocketDataKey", new NSData(message.toString().getBytes(StandardCharsets.UTF_8)));
        send("_rpc_forwardSocketData:", args);
    }

    void detach(ProtocolSession session) throws IOException {
        try {
            if (!closed.get()) send("_rpc_forwardDidClose:", socketArgs(session));
        } finally {
            release(session);
        }
    }

    private void release(ProtocolSession session) {
        sessions.remove(session.id, session);
        owners.remove(session.target.id(), session);
    }

    long nextId() {
        return identifiers.incrementAndGet();
    }

    private void send(String selector, NSDictionary arguments) throws IOException {
        ensureOpen();
        arguments.put("WIRConnectionIdentifierKey", connectionId);
        NSDictionary message = dict("__selector", selector);
        message.put("__argument", arguments);
        try {
            transport.send(message);
        } catch (IOException error) {
            terminate(error);
            throw error;
        }
    }

    private void receiveLoop() {
        try {
            while (!closed.get()) handle(transport.receive());
        } catch (IOException | RuntimeException error) {
            if (!closed.get()) terminate(new IOException("WebInspector receive failed", error));
        }
    }

    private void handle(NSDictionary message) throws IOException {
        String selector = Target.requiredString(message, "__selector");
        if (!(message.get("__argument") instanceof NSDictionary argument)) throw new IOException("Missing WebInspector RPC argument");
        if (selector.equals("_rpc_applicationSentData:")) {
            String destination = Target.requiredString(argument, "WIRDestinationKey");
            ProtocolSession session = sessions.get(destination);
            if (session == null) {
                logger.debug("Ignoring message for detached WebInspector session {}", destination);
                return;
            }
            NSObject data = argument.get("WIRMessageDataKey");
            String json;
            if (data instanceof NSData bytes) json = new String(bytes.bytes(), StandardCharsets.UTF_8);
            else if (data instanceof NSString text) json = text.getContent();
            else throw new IOException("WebInspector message data must contain JSON bytes or text");
            try {
                session.receive(JsonParser.parseString(json).getAsJsonObject());
            } catch (IOException | RuntimeException error) {
                session.fail(new IOException("WebInspector session receive failed", error));
                closeFailedSession(session, error);
                logger.warn("WebInspector session {} failed", destination, error);
            }
            return;
        }
        List<String> listings = new ArrayList<>();
        synchronized (state) {
            switch (selector) {
                case "_rpc_reportCurrentState:" -> automationAvailability = Target.string(argument, "WIRAutomationAvailabilityKey");
                case "_rpc_reportConnectedApplicationList:" -> {
                    if (!(argument.get("WIRApplicationDictionaryKey") instanceof NSDictionary items)) throw new IOException("Missing application dictionary");
                    applications.clear();
                    for (NSObject item : items.values()) {
                        Target.Application app = Target.Application.parse((NSDictionary) item);
                        applications.put(app.id(), app);
                        listings.add(app.id());
                    }
                    pages.keySet().retainAll(applications.keySet());
                    applicationListReceived = true;
                }
                case "_rpc_applicationConnected:", "_rpc_applicationUpdated:" -> {
                    Target.Application app = Target.Application.parse(argument);
                    applications.put(app.id(), app);
                    listings.add(app.id());
                }
                case "_rpc_applicationSentListing:" -> {
                    String appId = Target.requiredString(argument, "WIRApplicationIdentifierKey");
                    if (!(argument.get("WIRListingKey") instanceof NSDictionary items)) throw new IOException("Missing page listing");
                    Map<Integer, Target.Page> updated = new LinkedHashMap<>();
                    for (NSObject item : items.values()) {
                        Target.Page page = Target.Page.parse((NSDictionary) item);
                        updated.put(page.id(), page);
                    }
                    pages.put(appId, updated);
                    for (ProtocolSession session : List.copyOf(sessions.values())) {
                        if (session.target.application().id().equals(appId) && !updated.containsKey(session.target.page().id())) {
                            session.fail(new IOException("WebInspector page closed"));
                            release(session);
                        }
                    }
                }
                case "_rpc_applicationDisconnected:" -> {
                    String appId = Target.requiredString(argument, "WIRApplicationIdentifierKey");
                    applications.remove(appId);
                    pages.remove(appId);
                    for (ProtocolSession session : List.copyOf(sessions.values())) {
                        if (session.target.application().id().equals(appId)) {
                            session.fail(new IOException("WebInspector application disconnected"));
                            release(session);
                        }
                    }
                }
                default -> logger.debug("WebInspector notification: {}", selector);
            }
            state.notifyAll();
        }
        for (String app : listings) send("_rpc_forwardGetListing:", dict("WIRApplicationIdentifierKey", app));
    }

    private <T> T waitFor(Supplier<T> result, String description) throws IOException {
        long deadline = System.nanoTime() + timeout.toNanos();
        synchronized (state) {
            while (true) {
                ensureOpen();
                T value = result.get();
                if (value != null) return value;
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) throw new java.net.SocketTimeoutException("Timed out waiting for WebInspector " + description);
                try {
                    TimeUnit.NANOSECONDS.timedWait(state, remaining);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Interrupted waiting for WebInspector " + description, error);
                }
            }
        }
    }

    void ensureOpen() throws IOException {
        if (closed.get()) throw new IOException("WebInspector connection is closed", failure);
    }

    private void terminate(IOException error) {
        failure = error;
        try {
            close();
        } catch (IOException closeError) {
            error.addSuppressed(closeError);
        }
        logger.warn("WebInspector connection terminated: {}", error.getMessage(), error);
    }

    @Override
    public void close() throws IOException {
        if (!closed.compareAndSet(false, true)) return;
        IOException error = failure == null ? new IOException("WebInspector closed") : failure;
        sessions.values().forEach(session -> session.fail(error));
        sessions.clear();
        owners.clear();
        synchronized (state) {
            state.notifyAll();
        }
        try {
            transport.close();
        } finally {
            if (reader != null) reader.interrupt();
        }
    }

    static NSDictionary dict(String key, Object value) {
        NSDictionary result = new NSDictionary();
        result.put(key, value);
        return result;
    }
}
