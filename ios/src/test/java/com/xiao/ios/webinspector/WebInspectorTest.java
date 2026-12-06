package com.xiao.ios.webinspector;

import com.google.gson.JsonObject;
import com.xiao.ios.lockdown.lockdownService.webinspector.WebInspectorTransport;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import org.mockito.MockedStatic;
import org.testng.annotations.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

import static com.xiao.ios.webinspector.ScriptedInspectorTransport.*;
import static org.testng.Assert.*;
import static org.mockito.Mockito.*;

public class WebInspectorTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(2);

    @Test
    public void selectsOnlyTheRequestedDeviceAndBoundsDiscoveryReads() throws Exception {
        MuxdClient discovery = mock(MuxdClient.class);
        Stream stream = mock(Stream.class);
        java.net.Socket socket = mock(java.net.Socket.class);
        MuxdDeviceInfos other = mock(MuxdDeviceInfos.class);
        MuxdDeviceInfos selected = mock(MuxdDeviceInfos.class);
        when(other.getUDID()).thenReturn("other-device");
        when(selected.getUDID()).thenReturn("requested-device");
        when(discovery.getUsbmuxdStream()).thenReturn(stream);
        when(stream.getSocket()).thenReturn(socket);
        when(discovery.listDevice()).thenReturn(List.of(other, selected), List.of(other));
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        try (MockedStatic<MuxdDeviceClientFactory> factory = mockStatic(MuxdDeviceClientFactory.class);
             MockedStatic<WebInspectorTransport> service = mockStatic(WebInspectorTransport.class)) {
            factory.when(() -> MuxdDeviceClientFactory.create("requested-device", "WebInspector-discovery")).thenReturn(discovery);
            service.when(() -> WebInspectorTransport.timeoutMillis(TIMEOUT)).thenReturn(2000);
            service.when(() -> WebInspectorTransport.open(selected, TIMEOUT)).thenReturn(transport);
            try (WebInspector inspector = WebInspector.open("requested-device", TIMEOUT)) {
                assertEquals(inspector.targets().size(), 2);
            }
            assertTrue(expectThrows(IOException.class, () -> WebInspector.open("requested-device", TIMEOUT))
                    .getMessage().contains("Device not found"));
            service.verify(() -> WebInspectorTransport.open(selected, TIMEOUT));
            verify(socket, times(2)).setSoTimeout(2000);
            verify(discovery, times(2)).close();
        }
    }

    @Test
    public void discoversQualifiedPagesAndReplacesListings() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.pages.put(APP_A, List.of(page(1, "WIRTypeWebPage"), page(2, "WIRTypeWebPage")));
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT)) {
            assertEquals(inspector.applications().size(), 2);
            assertEquals(inspector.targets().size(), 3);
            assertEquals(inspector.target(APP_A + ":1").page().url(), "");
            transport.pages.put(APP_A, List.of(page(2, "WIRTypeJavaScript")));
            transport.listing(APP_A);
            awaitCondition(() -> {
                try { return inspector.targets().size() == 2; }
                catch (IOException error) { throw new AssertionError(error); }
            });
            expectThrows(WebInspectorException.class, () -> inspector.target(APP_A + ":1"));
            assertNotNull(inspector.target(APP_B + ":1"));
            assertTrue(transport.sent.stream().allMatch(message -> message.get("__selector").toString().endsWith(":")));
        }
        assertTrue(transport.closed.get());
    }

    @Test
    public void routesOutOfOrderInnerResponsesWithoutConfusingOuterAcknowledgementsOrSessions() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.respond = command -> { };
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT);
             InspectorSession first = inspector.inspect(APP_A + ":1");
             InspectorSession second = inspector.inspect(APP_B + ":1")) {
            CompletableFuture<JsonObject> a = first.commandAsync("Runtime.evaluate", json("{\"expression\":\"1\"}"));
            Command ca = transport.nextCommand();
            CompletableFuture<JsonObject> b = second.commandAsync("Runtime.evaluate", json("{\"expression\":\"2\"}"));
            Command cb = transport.nextCommand();
            CompletableFuture<JsonObject> c = first.commandAsync("Runtime.evaluate", json("{\"expression\":\"3\"}"));
            Command cc = transport.nextCommand();
            assertFalse(a.isDone(), "An outer ACK is not the command result");
            transport.reply(cc, json("{\"value\":3}"));
            assertEquals(c.get(1, TimeUnit.SECONDS).get("value").getAsInt(), 3);
            JsonObject misrouted = json("{\"result\":{\"wrong\":true}}");
            misrouted.add("id", cb.inner().get("id"));
            transport.event(first.sessionId(), misrouted);
            transport.reply(ca, json("{\"value\":1}"));
            assertEquals(a.get(1, TimeUnit.SECONDS).get("value").getAsInt(), 1);
            assertFalse(b.isDone());
            transport.reply(cb, json("{\"value\":2}"));
            assertEquals(b.get(1, TimeUnit.SECONDS).get("value").getAsInt(), 2);
        }
    }

    @Test
    public void surfacesOuterErrorsAndDetachesSocket() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.rejectOuter = true;
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT)) {
            try (InspectorSession session = inspector.inspect(APP_A + ":1")) {
                WebInspectorException error = expectThrows(WebInspectorException.class, () -> session.command("Runtime.enable"));
                assertEquals(error.protocolError().get("code").getAsInt(), -32001);
                transport.rejectOuter = false;
                transport.respond = command -> transport.reply(command, json("{\"result\":{\"type\":\"object\",\"subtype\":\"error\"},\"wasThrown\":true}"));
                assertTrue(expectThrows(WebInspectorException.class, () -> session.evaluate("throw new Error()", true))
                        .getMessage().contains("JavaScript"));
            }
            assertTrue(transport.sent.stream().anyMatch(message -> message.get("__selector").toString().equals("_rpc_forwardDidClose:")));
        }
    }

    @Test
    public void timesOutCommandsAndFailedHandshakeClosesTransport() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.respond = command -> { };
        try (WebInspector inspector = WebInspector.open(transport, Duration.ofMillis(200));
             InspectorSession session = inspector.inspect(APP_A + ":1")) {
            expectThrows(SocketTimeoutException.class, () -> session.command("Runtime.enable"));
        }
        ScriptedInspectorTransport stalled = new ScriptedInspectorTransport();
        stalled.reportApplications = false;
        expectThrows(SocketTimeoutException.class, () -> WebInspector.open(stalled, Duration.ofMillis(100)));
        assertTrue(stalled.closed.get());
        ScriptedInspectorTransport invalid = new ScriptedInspectorTransport();
        expectThrows(IllegalArgumentException.class, () -> WebInspector.open(invalid, Duration.ZERO));
        assertTrue(invalid.closed.get());
    }

    @Test
    public void eofFailsPendingRequestsAndEventWaiters() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.pages.put(APP_A, List.of(page(1, "WIRTypeJavaScript")));
        transport.respond = command -> { };
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT);
             InspectorSession session = inspector.inspect(APP_A + ":1");
             ExecutorService worker = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletableFuture<JsonObject> pending = session.commandAsync("Runtime.enable", new JsonObject());
            Future<JsonObject> event = worker.submit(() -> session.pollEvent(Duration.ofSeconds(30)));
            transport.disconnect();
            assertTrue(expectThrows(ExecutionException.class, () -> pending.get(1, TimeUnit.SECONDS)).getCause() instanceof IOException);
            assertTrue(expectThrows(ExecutionException.class, () -> event.get(1, TimeUnit.SECONDS)).getCause() instanceof IOException);
            expectThrows(IOException.class, inspector::targets);
        }
    }

    @Test
    public void handlesFlatJavaScriptAndProcessSwap() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.workerFirst = true;
        transport.pages.put(APP_B, List.of(page(1, "WIRTypeJavaScript")));
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT);
             InspectorSession page = inspector.inspect(APP_A + ":1");
             InspectorSession script = inspector.inspect(APP_B + ":1")) {
            script.evaluate("1+1", true);
            assertNull(transport.nextCommand().target(), "JSContext uses a flat protocol");
            page.command("Runtime.enable");
            assertEquals(transport.nextCommand().target(), "target-" + APP_A, "Do not attach to an earlier worker target");
            transport.event(page.sessionId(), json("{\"method\":\"Target.didCommitProvisionalTarget\",\"params\":{\"newTargetId\":\"new-process\"}}"));
            JsonObject event;
            do { event = page.pollEvent(TIMEOUT); } while (event != null && !event.get("method").getAsString().equals("Target.didCommitProvisionalTarget"));
            assertNotNull(event);
            Command replay = transport.nextCommand();
            assertEquals(replay.method(), "Runtime.enable");
            assertEquals(replay.target(), "new-process");
            page.evaluate("1+1", true);
            assertEquals(transport.nextCommand().target(), "new-process");
        }
    }

    @Test
    public void targetDestructionFailsInFlightCommandsWithoutWaitingForTimeout() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.respond = command -> { };
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT);
             InspectorSession session = inspector.inspect(APP_A + ":1")) {
            CompletableFuture<JsonObject> pending = session.commandAsync("Runtime.enable", new JsonObject());
            transport.event(session.sessionId(), json("{\"method\":\"Target.targetDestroyed\",\"params\":{\"targetId\":\"target-" + APP_A + "\"}}"));
            Throwable failure = expectThrows(ExecutionException.class, () -> pending.get(1, TimeUnit.SECONDS)).getCause();
            assertTrue(failure instanceof IOException);
            assertTrue(failure.getMessage().contains("target destroyed"));
        }
    }

    @Test
    public void queueOverflowClosesOnlyTheAffectedSession() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT);
             InspectorSession noisy = inspector.inspect(APP_A + ":1");
             InspectorSession healthy = inspector.inspect(APP_B + ":1")) {
            for (int i = 0; i < 1025; i++) transport.event(noisy.sessionId(), json("{\"method\":\"Console.messagesCleared\",\"params\":{}}"));
            awaitCondition(noisy::isClosed);
            assertEquals(healthy.evaluate("1+1", true).getAsJsonObject("result").get("value").getAsInt(), 2);
            assertEquals(inspector.targets().size(), 2);
        }
    }

    @Test
    public void rejectsDuplicateLocalAttachmentAndPageClosureFailsPendingCommand() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.respond = command -> { };
        try (WebInspector inspector = WebInspector.open(transport, TIMEOUT);
             InspectorSession session = inspector.inspect(APP_A + ":1")) {
            expectThrows(WebInspectorException.class, () -> inspector.inspect(APP_A + ":1"));
            CompletableFuture<JsonObject> pending = session.commandAsync("Runtime.enable", new JsonObject());
            transport.pages.put(APP_A, List.of());
            transport.listing(APP_A);
            assertTrue(expectThrows(ExecutionException.class, () -> pending.get(1, TimeUnit.SECONDS)).getCause() instanceof IOException);
            assertTrue(session.isClosed());
        }
    }

    static void awaitCondition(BooleanSupplier condition) throws InterruptedException {
        long end = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() >= end) fail("Condition did not become true");
            Thread.sleep(5);
        }
    }
}
