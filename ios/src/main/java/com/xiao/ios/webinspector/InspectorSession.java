package com.xiao.ios.webinspector;

import com.google.gson.*;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public final class InspectorSession extends ProtocolSession {
    private final CompletableFuture<String> firstTarget = new CompletableFuture<>();
    private volatile String targetId;
    private final Map<String, JsonObject> enabledDomains = new ConcurrentHashMap<>();

    InspectorSession(WebInspector inspector, Target target) {
        super(inspector, target, null);
    }

    void initialize() throws IOException {
        if (!target.page().isJavaScript()) {
            await(firstTarget.orTimeout(inspector.timeout().toNanos(), TimeUnit.NANOSECONDS));
        }
    }

    @Override
    public CompletableFuture<JsonObject> commandAsync(String method, JsonObject parameters) {
        JsonObject inner = message(method, parameters);
        String current = targetId;
        if (current == null && !target.page().isJavaScript()) {
            return CompletableFuture.failedFuture(new IOException("The inspected target is not available"));
        }
        // Inner and outer IDs share one allocator but have independent pending responses.
        CompletableFuture<JsonObject> response = current == null ? request(inner) : wrappedRequest(inner, current);
        return response.whenComplete((result, error) -> {
            if (error == null) {
                if (method.endsWith(".enable")) enabledDomains.put(method, parameters.deepCopy());
                else if (method.endsWith(".disable")) enabledDomains.remove(method.substring(0, method.length() - 7) + "enable");
            }
        });
    }

    @Override
    void receive(JsonObject message) throws IOException {
        if (!message.has("method")) {
            super.receive(message);
            return;
        }
        String method = message.get("method").getAsString();
        JsonObject params = message.has("params") ? message.getAsJsonObject("params") : new JsonObject();
        switch (method) {
            case "Target.targetCreated" -> {
                JsonObject info = params.getAsJsonObject("targetInfo");
                if (info.has("isPaused") && info.get("isPaused").getAsBoolean()) {
                    JsonObject resume = new JsonObject();
                    resume.add("targetId", info.get("targetId"));
                    request(message("Target.resume", resume)).whenComplete((result, error) -> {
                        if (error != null) fail(new IOException("Failed to resume WebKit target", error));
                    });
                }
                if (targetId == null && isPrimary(info) && (!info.has("isProvisional") || !info.get("isProvisional").getAsBoolean())) {
                    targetId = info.get("targetId").getAsString();
                    firstTarget.complete(targetId);
                }
                event(message);
            }
            case "Target.didCommitProvisionalTarget" -> {
                targetId = params.get("newTargetId").getAsString();
                enabledDomains.forEach((methodName, arguments) -> commandAsync(methodName, arguments)
                        .whenComplete((result, error) -> {
                            if (error != null) fail(new IOException("Failed to restore WebKit domain after navigation: " + methodName, error));
                        }));
                event(message);
            }
            case "Target.dispatchMessageFromTarget" -> {
                JsonObject inner = JsonParser.parseString(params.get("message").getAsString()).getAsJsonObject();
                if (!inner.has("id") && params.has("targetId") && !params.get("targetId").getAsString().equals(targetId)) {
                    return;
                }
                super.receive(inner);
            }
            case "Target.targetDestroyed" -> {
                String destroyed = params.get("targetId").getAsString();
                targetDestroyed(destroyed);
                if (destroyed.equals(targetId)) {
                    targetId = null;
                }
                event(message);
            }
            default -> super.receive(message);
        }
    }

    private boolean isPrimary(JsonObject info) {
        if (!info.has("type")) return true;
        String type = info.get("type").getAsString();
        return switch (target.page().type()) {
            case "WIRTypeWeb", "WIRTypePage", "WIRTypeWebPage" -> type.equals("page");
            case "WIRTypeServiceWorker" -> type.equals("service-worker") || type.equals("worker");
            default -> true;
        };
    }

    @Override
    void fail(IOException error) {
        super.fail(error);
        firstTarget.completeExceptionally(error);
    }

    public JsonObject evaluate(String expression, boolean returnByValue) throws IOException {
        JsonObject parameters = new JsonObject();
        parameters.addProperty("expression", expression);
        parameters.addProperty("returnByValue", returnByValue);
        parameters.addProperty("generatePreview", true);
        JsonObject result = command("Runtime.evaluate", parameters);
        if (result.has("wasThrown") && result.get("wasThrown").getAsBoolean()) {
            throw new WebInspectorException("JavaScript evaluation threw: " + result);
        }
        return result;
    }
}
