package com.xiao.ios.webinspector;

import com.google.gson.JsonObject;
import org.testng.annotations.Test;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static com.xiao.ios.webinspector.ScriptedInspectorTransport.*;
import static org.testng.Assert.*;

public class CdpBridgeTest {
    @Test
    public void translatesPropertiesPromisesExceptionsAndExplicitUnsupportedMethods() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.respond = command -> {
            if (command.method().equals("Runtime.evaluate")) {
                transport.reply(command, json("{\"result\":{\"type\":\"object\",\"className\":\"Promise\",\"objectId\":\"promise-1\"}}"));
            } else if (command.method().equals("Runtime.awaitPromise")) {
                assertEquals(command.parameters().get("promiseObjectId").getAsString(), "promise-1");
                transport.reply(command, json("{\"result\":{\"type\":\"object\",\"subtype\":\"error\",\"description\":\"failure\"},\"wasThrown\":true}"));
            } else transport.defaultResponse(command);
        };
        try (WebInspector inspector = WebInspector.open(transport, Duration.ofSeconds(2));
             InspectorSession session = inspector.inspect(APP_A + ":1")) {
            CdpBridge bridge = new CdpBridge(session);
            JsonObject properties = bridge.handle(json("{\"id\":9,\"method\":\"Runtime.getProperties\",\"params\":{\"objectId\":\"object-1\"}}"))
                    .get(1, TimeUnit.SECONDS);
            assertEquals(properties.get("id").getAsInt(), 9);
            assertTrue(properties.getAsJsonObject("result").has("result"));
            assertFalse(properties.getAsJsonObject("result").has("properties"));
            JsonObject thrown = bridge.handle(json("{\"id\":10,\"method\":\"Runtime.evaluate\",\"params\":{\"expression\":\"Promise.reject('failure')\",\"awaitPromise\":true}}"))
                    .get(1, TimeUnit.SECONDS);
            assertTrue(thrown.getAsJsonObject("result").has("exceptionDetails"));
            JsonObject unsupported = bridge.handle(json("{\"id\":11,\"method\":\"Tracing.start\"}")).get();
            assertEquals(unsupported.get("id").getAsInt(), 11);
            assertEquals(unsupported.getAsJsonObject("error").get("code").getAsInt(), -32601);
            JsonObject invalid = bridge.handle(json("{\"id\":12,\"method\":\"Runtime.evaluate\",\"params\":[]}")).get();
            assertEquals(invalid.getAsJsonObject("error").get("code").getAsInt(), -32600);
        }
    }

    @Test
    public void convertsConsoleAndContextEventsAndDoesNotLeakWebKitTargetEvents() throws Exception {
        try (WebInspector inspector = WebInspector.open(new ScriptedInspectorTransport(), Duration.ofSeconds(2));
             InspectorSession session = inspector.inspect(APP_A + ":1")) {
            CdpBridge bridge = new CdpBridge(session);
            JsonObject context = bridge.event(json("{\"method\":\"Runtime.executionContextCreated\",\"params\":{\"context\":{\"id\":4,\"isPageContext\":true,\"frameId\":\"f\"}}}"));
            assertTrue(context.getAsJsonObject("params").getAsJsonObject("context").getAsJsonObject("auxData").get("isDefault").getAsBoolean());
            JsonObject console = bridge.event(json("{\"method\":\"Console.messageAdded\",\"params\":{\"message\":{\"type\":\"log\",\"level\":\"info\",\"text\":\"hello\",\"timestamp\":12.5}}}"));
            assertEquals(console.get("method").getAsString(), "Runtime.consoleAPICalled");
            assertEquals(console.getAsJsonObject("params").get("executionContextId").getAsInt(), 4);
            assertEquals(console.getAsJsonObject("params").get("timestamp").getAsDouble(), 12500.0);
            assertNull(bridge.event(json("{\"method\":\"Target.targetCreated\",\"params\":{}}")));
        }
    }
}
