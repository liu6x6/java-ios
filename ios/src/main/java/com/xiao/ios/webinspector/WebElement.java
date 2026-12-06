package com.xiao.ios.webinspector;

import com.google.gson.*;
import java.io.IOException;

public final class WebElement {
    private final AutomationSession session;
    private final JsonObject reference;
    private final String window;
    private final String frame;

    WebElement(AutomationSession session, JsonObject reference, String window, String frame) {
        this.session = session;
        this.reference = reference.deepCopy();
        this.window = window;
        this.frame = frame;
    }

    public String nodeHandle() {
        return reference.get("session-node-" + session.sessionId()).getAsString();
    }

    public String text() throws IOException {
        return evaluate("function(element) { return element.innerText || element.textContent || ''; }").getAsString();
    }

    public JsonElement attribute(String name) throws IOException {
        return evaluate("function(element, name) { return element.getAttribute(name); }", name);
    }

    public JsonObject layout() throws IOException {
        checkContext();
        JsonObject parameters = session.contextParameters();
        parameters.addProperty("nodeHandle", nodeHandle());
        parameters.addProperty("scrollIntoViewIfNeeded", true);
        parameters.addProperty("coordinateSystem", "LayoutViewport");
        return session.command("computeElementLayout", parameters);
    }

    public void click() throws IOException {
        JsonObject layout = layout();
        if (layout.has("isObscured") && layout.get("isObscured").getAsBoolean()) {
            throw new WebInspectorException("Element is obscured by another element");
        }
        if ("option".equals(evaluate("function(element) { return element.tagName.toLowerCase(); }").getAsString())) {
            JsonObject parameters = session.contextParameters();
            parameters.addProperty("nodeHandle", nodeHandle());
            session.command("selectOptionElement", parameters);
            return;
        }
        if (!layout.has("inViewCenterPoint") || layout.get("inViewCenterPoint").isJsonNull()) {
            throw new WebInspectorException("Element is not in the viewport");
        }
        JsonObject parameters = session.windowParameters();
        parameters.add("position", layout.getAsJsonObject("inViewCenterPoint").deepCopy());
        parameters.addProperty("button", "Left");
        parameters.addProperty("interaction", "SingleClick");
        parameters.add("modifiers", new JsonArray());
        session.command("performMouseInteraction", parameters);
    }

    public void sendKeys(String text) throws IOException {
        evaluate("""
                function(element) {
                    if (element.disabled || element.readOnly) throw new Error('Element is not editable');
                    element.focus();
                    if (document.activeElement !== element) throw new Error('Element cannot be focused');
                }
                """);
        JsonArray interactions = new JsonArray();
        text.codePoints().forEach(codePoint -> {
            JsonObject interaction = new JsonObject();
            interaction.addProperty("type", "InsertByKey");
            if (codePoint == '\n') interaction.addProperty("key", "Enter");
            else if (codePoint == '\t') interaction.addProperty("key", "Tab");
            else interaction.addProperty("text", new String(Character.toChars(codePoint)));
            interactions.add(interaction);
        });
        JsonObject parameters = session.windowParameters();
        parameters.add("interactions", interactions);
        session.command("performKeyboardInteractions", parameters);
    }

    public void clear() throws IOException {
        evaluate("""
                function(element) {
                    if (element.disabled || element.readOnly) throw new Error('Element is not editable');
                    if (element.isContentEditable) element.textContent = '';
                    else if (element instanceof HTMLInputElement || element instanceof HTMLTextAreaElement) {
                        const prototype = element instanceof HTMLInputElement ? HTMLInputElement.prototype : HTMLTextAreaElement.prototype;
                        Object.getOwnPropertyDescriptor(prototype, 'value').set.call(element, '');
                    } else throw new Error('Element is not a text input');
                    element.dispatchEvent(new Event('input', {bubbles: true}));
                    element.dispatchEvent(new Event('change', {bubbles: true}));
                }
                """);
    }

    private JsonElement evaluate(String function, Object... arguments) throws IOException {
        checkContext();
        Object[] values = new Object[arguments.length + 1];
        values[0] = reference;
        System.arraycopy(arguments, 0, values, 1, arguments.length);
        return session.evaluateFunction(function, values);
    }

    private void checkContext() throws IOException {
        session.requireContext(window, frame);
    }
}
