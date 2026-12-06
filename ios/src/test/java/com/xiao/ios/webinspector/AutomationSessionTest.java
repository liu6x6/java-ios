package com.xiao.ios.webinspector;

import com.google.gson.*;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static com.xiao.ios.webinspector.ScriptedInspectorTransport.*;
import static org.testng.Assert.*;

public class AutomationSessionTest {
    @Test
    public void navigatesFindsAndUsesNativeMouseKeyboardWithSafeJsonArguments() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        AtomicReference<Command> mouse = new AtomicReference<>();
        AtomicReference<Command> keyboard = new AtomicReference<>();
        String selector = "input[data-value=\"quote'\\\u4e2d\"]";
        transport.respond = command -> {
            switch (command.method()) {
                case "Automation.evaluateJavaScriptFunction" -> {
                    String function = command.parameters().get("function").getAsString();
                    JsonArray arguments = command.parameters().getAsJsonArray("arguments");
                    JsonElement value;
                    if (function.contains("querySelectorAll")) {
                        assertEquals(JsonParser.parseString(arguments.get(1).getAsString()).getAsString(), selector);
                        JsonObject element = new JsonObject();
                        element.addProperty("session-node-" + command.session(), "node-42");
                        JsonArray elements = new JsonArray();
                        elements.add(element);
                        value = elements;
                    } else if (function.contains("tagName")) {
                        value = new JsonPrimitive("input");
                    } else {
                        value = JsonNull.INSTANCE;
                    }
                    JsonObject result = new JsonObject();
                    result.addProperty("result", value.toString());
                    transport.reply(command, result);
                }
                case "Automation.computeElementLayout" -> {
                    assertEquals(command.parameters().get("nodeHandle").getAsString(), "node-42");
                    transport.reply(command, json("{\"inViewCenterPoint\":{\"x\":12,\"y\":34},\"isObscured\":false}"));
                }
                case "Automation.performMouseInteraction" -> {
                    mouse.set(command);
                    transport.defaultResponse(command);
                }
                case "Automation.performKeyboardInteractions" -> {
                    keyboard.set(command);
                    transport.defaultResponse(command);
                }
                default -> transport.defaultResponse(command);
            }
        };
        try (WebInspector inspector = WebInspector.open(transport, Duration.ofSeconds(2))) {
            try (AutomationSession session = inspector.automation("com.apple.mobilesafari")) {
                session.navigate("https://example.test/?q=\"safe\"");
                WebElement element = session.findElement(AutomationSession.By.CSS, selector);
                element.click();
                element.sendKeys("A\uD83D\uDE00\n");
                assertEquals(mouse.get().parameters().getAsJsonObject("position").get("x").getAsInt(), 12);
                JsonArray keys = keyboard.get().parameters().getAsJsonArray("interactions");
                assertEquals(keys.size(), 3);
                assertEquals(keys.get(1).getAsJsonObject().get("text").getAsString(), "\uD83D\uDE00");
                assertEquals(keys.get(2).getAsJsonObject().get("key").getAsString(), "Enter");
                assertTrue(session.executeScript("return null;").isJsonNull());
                session.switchFrame("child-frame");
                expectThrows(WebInspectorException.class, element::click);
            }
            List<Command> commands = transport.commands.stream().toList();
            Command closed = commands.stream().filter(command -> command.method().equals("Automation.closeBrowsingContext"))
                    .findFirst().orElseThrow();
            assertEquals(closed.parameters().get("handle").getAsString(), "owned-window");
            assertTrue(transport.sent.stream().anyMatch(message -> message.get("__selector").toString().equals("_rpc_forwardDidClose:")));
        }
    }

    @Test
    public void rejectsMissingOrObscuredElementsAndDisabledAutomation() throws Exception {
        ScriptedInspectorTransport transport = new ScriptedInspectorTransport();
        transport.respond = command -> {
            if (command.method().equals("Automation.evaluateJavaScriptFunction")) transport.reply(command, json("{\"result\":\"[]\"}"));
            else if (command.method().equals("Automation.computeElementLayout")) transport.reply(command, json("{\"isObscured\":true}"));
            else transport.defaultResponse(command);
        };
        try (WebInspector inspector = WebInspector.open(transport, Duration.ofSeconds(2));
             AutomationSession session = inspector.automation("com.apple.mobilesafari")) {
            expectThrows(WebInspectorException.class, () -> session.findElement(AutomationSession.By.CSS, "#missing"));
            JsonObject reference = new JsonObject();
            reference.addProperty("session-node-" + session.sessionId(), "hidden");
            WebElement element = new WebElement(session, reference, session.window(), "");
            expectThrows(WebInspectorException.class, element::click);
            assertFalse(transport.commands.stream().anyMatch(command -> command.method().equals("Automation.performMouseInteraction")));
        }
        ScriptedInspectorTransport disabled = new ScriptedInspectorTransport();
        disabled.automationAvailable = false;
        try (WebInspector inspector = WebInspector.open(disabled, Duration.ofSeconds(2))) {
            assertTrue(expectThrows(WebInspectorException.class, () -> inspector.automation("com.apple.mobilesafari"))
                    .getMessage().contains("Remote Automation"));
        }
    }
}
