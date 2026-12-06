package com.xiao.ios.webinspector;

import com.google.gson.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Stateful Safari automation. Use one calling thread per session. */
public final class AutomationSession extends ProtocolSession {
    public enum By { CSS, XPATH, ID, NAME, TAG_NAME }
    private static final Gson JSON = new Gson();
    private final Set<String> ownedWindows = new LinkedHashSet<>();
    private String window;
    private String frame = "";

    AutomationSession(WebInspector inspector, Target target, String id) {
        super(inspector, target, id);
    }

    void start() throws IOException {
        newWindow();
    }

    @Override
    public CompletableFuture<JsonObject> commandAsync(String method, JsonObject parameters) {
        return request(message(method.startsWith("Automation.") ? method : "Automation." + method, parameters));
    }

    public String newWindow() throws IOException {
        String handle = command("createBrowsingContext").get("handle").getAsString();
        ownedWindows.add(handle);
        switchWindow(handle);
        return handle;
    }

    public JsonArray windows() throws IOException {
        return command("getBrowsingContexts").getAsJsonArray("contexts");
    }

    public void switchWindow(String handle) throws IOException {
        JsonObject parameters = new JsonObject();
        parameters.addProperty("browsingContextHandle", java.util.Objects.requireNonNull(handle));
        parameters.addProperty("frameHandle", "");
        command("switchToBrowsingContext", parameters);
        window = handle;
        frame = "";
    }

    public String window() {
        return window;
    }

    public void switchFrame(String handle) throws IOException {
        JsonObject parameters = browsingContextParameters();
        parameters.addProperty("frameHandle", java.util.Objects.requireNonNull(handle));
        command("switchToBrowsingContext", parameters);
        frame = handle;
    }

    public void navigate(String url) throws IOException {
        JsonObject parameters = windowParameters();
        parameters.addProperty("url", url);
        parameters.addProperty("pageLoadTimeout", inspector.timeout().toMillis());
        command("navigateBrowsingContext", parameters);
        frame = "";
    }

    public void back() throws IOException {
        navigation("goBackInBrowsingContext");
    }

    public void forward() throws IOException {
        navigation("goForwardInBrowsingContext");
    }

    public void reload() throws IOException {
        navigation("reloadBrowsingContext");
    }

    private void navigation(String method) throws IOException {
        JsonObject parameters = windowParameters();
        parameters.addProperty("pageLoadTimeout", inspector.timeout().toMillis());
        command(method, parameters);
        frame = "";
    }

    public JsonElement evaluateFunction(String function, Object... arguments) throws IOException {
        JsonObject parameters = contextParameters();
        parameters.addProperty("function", function);
        JsonArray values = new JsonArray();
        for (Object value : arguments) values.add(JSON.toJson(value));
        parameters.add("arguments", values);
        JsonObject result = command("evaluateJavaScriptFunction", parameters);
        if (!result.has("result") || !result.get("result").isJsonPrimitive()) {
            throw new WebInspectorException("Automation returned no JSON result");
        }
        try {
            return JsonParser.parseString(result.get("result").getAsString());
        } catch (JsonParseException error) {
            throw new IOException("Automation returned invalid JSON", error);
        }
    }

    public JsonElement executeScript(String body, Object... arguments) throws IOException {
        return evaluateFunction("function() {\n" + body + "\n}", arguments);
    }

    public List<WebElement> findElements(By by, String selector) throws IOException {
        waitForNavigation();
        JsonElement result = evaluateFunction("""
                function(by, selector) {
                    switch (by) {
                        case 'CSS': return Array.from(document.querySelectorAll(selector));
                        case 'ID': { const node = document.getElementById(selector); return node ? [node] : []; }
                        case 'NAME': return Array.from(document.getElementsByName(selector));
                        case 'TAG_NAME': return Array.from(document.getElementsByTagName(selector));
                        case 'XPATH': {
                            const nodes = document.evaluate(selector, document, null, XPathResult.ORDERED_NODE_SNAPSHOT_TYPE, null);
                            return Array.from({length: nodes.snapshotLength}, (_, i) => nodes.snapshotItem(i));
                        }
                        default: throw new Error('Unsupported locator');
                    }
                }
                """, by.name(), selector);
        if (!result.isJsonArray()) throw new WebInspectorException("Element lookup did not return an array");
        List<WebElement> elements = new ArrayList<>();
        for (JsonElement element : result.getAsJsonArray()) {
            String key = "session-node-" + sessionId();
            if (!element.isJsonObject() || !element.getAsJsonObject().has(key)) {
                throw new WebInspectorException("Automation returned an invalid element reference");
            }
            elements.add(new WebElement(this, element.getAsJsonObject(), window, frame));
        }
        return List.copyOf(elements);
    }

    public WebElement findElement(By by, String selector) throws IOException {
        return findElements(by, selector).stream().findFirst()
                .orElseThrow(() -> new WebInspectorException("No element matches " + by + ": " + selector));
    }

    public void waitForNavigation() throws IOException {
        JsonObject parameters = contextParameters();
        parameters.addProperty("pageLoadTimeout", inspector.timeout().toMillis());
        command("waitForNavigationToComplete", parameters);
    }

    public byte[] screenshot() throws IOException {
        JsonObject parameters = windowParameters();
        parameters.addProperty("clipToViewport", true);
        if (!frame.isEmpty()) parameters.addProperty("frameHandle", frame);
        String data = command("takeScreenshot", parameters).get("data").getAsString();
        if (data.isEmpty()) throw new WebInspectorException("Automation returned an empty screenshot");
        try {
            return Base64.getDecoder().decode(data);
        } catch (IllegalArgumentException error) {
            throw new IOException("Invalid automation screenshot data", error);
        }
    }

    public void acceptDialog() throws IOException {
        command("acceptCurrentJavaScriptDialog", browsingContextParameters());
    }

    public void dismissDialog() throws IOException {
        command("dismissCurrentJavaScriptDialog", browsingContextParameters());
    }

    public void closeWindow() throws IOException {
        command("closeBrowsingContext", windowParameters());
        ownedWindows.remove(window);
        window = null;
        frame = "";
    }

    JsonObject windowParameters() {
        requireWindow();
        JsonObject parameters = new JsonObject();
        parameters.addProperty("handle", window);
        return parameters;
    }

    JsonObject browsingContextParameters() {
        requireWindow();
        JsonObject parameters = new JsonObject();
        parameters.addProperty("browsingContextHandle", window);
        return parameters;
    }

    JsonObject contextParameters() {
        JsonObject parameters = browsingContextParameters();
        parameters.addProperty("frameHandle", frame);
        return parameters;
    }

    void requireContext(String window, String frame) throws IOException {
        if (!java.util.Objects.equals(this.window, window) || !this.frame.equals(frame)) {
            throw new WebInspectorException("Element belongs to a different window or frame");
        }
    }

    private void requireWindow() {
        if (window == null) throw new IllegalStateException("Select or create a browsing context first");
    }

    @Override
    public void close() throws IOException {
        IOException failure = null;
        if (!isClosed()) {
            for (String handle : List.copyOf(ownedWindows)) {
                try {
                    JsonObject parameters = new JsonObject();
                    parameters.addProperty("handle", handle);
                    command("closeBrowsingContext", parameters);
                } catch (IOException error) {
                    if (failure == null) failure = error;
                    else failure.addSuppressed(error);
                }
            }
        }
        ownedWindows.clear();
        window = null;
        try {
            super.close();
        } catch (IOException error) {
            if (failure == null) failure = error;
            else failure.addSuppressed(error);
        }
        if (failure != null) throw failure;
    }
}
