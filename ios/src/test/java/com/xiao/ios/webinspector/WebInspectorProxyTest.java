package com.xiao.ios.webinspector;

import com.google.gson.*;
import org.testng.annotations.Test;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.*;

import static com.xiao.ios.webinspector.ScriptedInspectorTransport.*;
import static org.testng.Assert.*;

public class WebInspectorProxyTest {
    @Test
    public void servesDiscoveryAndConcurrentCdpAndNativeWebSocketsOnLoopbackOnly() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        try (WebInspector inspector = WebInspector.open(transport, Duration.ofSeconds(2));
             HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()) {
            try (WebInspectorProxy proxy = new WebInspectorProxy(inspector, 0)) {
                assertEquals(proxy.uri().getHost(), "127.0.0.1");
                HttpResponse<String> discovery = http.send(HttpRequest.newBuilder(proxy.uri().resolve("/json/list"))
                        .timeout(Duration.ofSeconds(2)).build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(discovery.statusCode(), 200);
                JsonArray targets = JsonParser.parseString(discovery.body()).getAsJsonArray();
                assertEquals(targets.size(), 2);
                JsonObject a = null;
                JsonObject b = null;
                for (JsonElement item : targets) {
                    if (item.getAsJsonObject().get("id").getAsString().equals(APP_A + ":1")) a = item.getAsJsonObject();
                    else b = item.getAsJsonObject();
                }
                assertNotNull(a);
                assertNotNull(b);
                JsonListener cdpEvents = new JsonListener();
                JsonListener rawEvents = new JsonListener();
                WebSocket cdp = http.newWebSocketBuilder().buildAsync(URI.create(a.get("webSocketDebuggerUrl").getAsString()), cdpEvents)
                        .get(3, TimeUnit.SECONDS);
                WebSocket raw = http.newWebSocketBuilder().buildAsync(URI.create(b.get("webKitDebuggerUrl").getAsString()), rawEvents)
                        .get(3, TimeUnit.SECONDS);
                try {
                    cdp.sendText("{\"id\":7,\"method\":\"Runtime.evaluate\",\"params\":{\"expression\":\"1+1\"}}", true).get(1, TimeUnit.SECONDS);
                    assertEquals(cdpEvents.response(7).getAsJsonObject("result").getAsJsonObject("result").get("value").getAsInt(), 2);
                    raw.sendText("{\"id\":7,\"method\":\"Heap.gc\"}", true).get(1, TimeUnit.SECONDS);
                    assertTrue(rawEvents.response(7).has("result"));
                    cdp.sendText("{\"id\":8,\"method\":\"Tracing.start\"}", true).get(1, TimeUnit.SECONDS);
                    assertEquals(cdpEvents.response(8).getAsJsonObject("error").get("code").getAsInt(), -32601);
                    cdp.sendText("{\"id\":9,\"method\":\"Runtime.getProperties\",\"params\":{\"objectId\":\"object\"}}", true).get(1, TimeUnit.SECONDS);
                    assertTrue(cdpEvents.response(9).getAsJsonObject("result").has("result"));
                    String session = transport.sessionApps.entrySet().stream().filter(entry -> entry.getValue().equals(APP_A))
                            .findFirst().orElseThrow().getKey();
                    transport.event(session, json("{\"method\":\"Console.messageAdded\",\"params\":{\"message\":{\"text\":\"hello\",\"type\":\"log\"}}}"));
                    assertEquals(cdpEvents.next().get("method").getAsString(), "Runtime.consoleAPICalled");
                } finally {
                    cdp.abort();
                    raw.abort();
                }
            }
            assertEquals(inspector.targets().size(), 2, "Proxy must not close the caller's inspector");
            assertTrue(transport.sent.stream().anyMatch(message -> message.get("__selector").toString().equals("_rpc_forwardDidClose:")));
        }
    }

    @Test
    public void rejectsForeignOriginAndUnknownTargetWithoutTouchingDeviceSessions() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        try (WebInspector inspector = WebInspector.open(transport, Duration.ofSeconds(2));
             WebInspectorProxy proxy = new WebInspectorProxy(inspector, 0);
             HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<String> denied = http.send(HttpRequest.newBuilder(proxy.uri().resolve("/json/list"))
                    .timeout(Duration.ofSeconds(2)).header("Origin", "https://untrusted.example").build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(denied.statusCode(), 403);
            ExecutionException unknown = expectThrows(ExecutionException.class, () -> http.newWebSocketBuilder()
                    .buildAsync(URI.create(proxy.uri().toString().replace("http:", "ws:") + "/devtools/page/missing"), new JsonListener())
                    .get(3, TimeUnit.SECONDS));
            assertTrue(unknown.getCause() instanceof WebSocketHandshakeException);
            assertEquals(((WebSocketHandshakeException) unknown.getCause()).getResponse().statusCode(), 404);
            assertTrue(transport.sessionApps.isEmpty());
            try (java.net.Socket socket = new java.net.Socket(java.net.Proxy.NO_PROXY)) {
                socket.connect(new java.net.InetSocketAddress("127.0.0.1", proxy.uri().getPort()), 2000);
                socket.setSoTimeout(2000);
                socket.getOutputStream().write("GET /json/list HTTP/1.1\r\nHost: rebinding.example\r\nConnection: close\r\n\r\n"
                        .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                assertTrue(new String(socket.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.US_ASCII).startsWith("HTTP/1.1 403"));
            }
        }
    }

    private static final class JsonListener implements WebSocket.Listener {
        private final BlockingQueue<JsonObject> messages = new LinkedBlockingQueue<>();
        private final StringBuilder fragments = new StringBuilder();

        @Override public void onOpen(WebSocket socket) { socket.request(1); }

        @Override public CompletionStage<?> onText(WebSocket socket, CharSequence text, boolean last) {
            fragments.append(text);
            if (last) {
                messages.add(json(fragments.toString()));
                fragments.setLength(0);
            }
            socket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        JsonObject next() throws InterruptedException {
            JsonObject message = messages.poll(3, TimeUnit.SECONDS);
            if (message == null) throw new AssertionError("Expected a WebSocket message");
            return message;
        }

        JsonObject response(int id) throws InterruptedException {
            JsonObject message;
            do { message = next(); } while (!message.has("id") || message.get("id").getAsInt() != id);
            return message;
        }
    }
}
