package com.xiao.ios.webinspector;

import com.google.gson.*;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

/** Deliberately limited CDP compatibility; raw WebKit is available separately. */
final class CdpBridge {
    private static final Set<String> DIRECT = Set.of(
            "Runtime.disable", "Runtime.releaseObject", "Runtime.releaseObjectGroup",
            "Debugger.disable", "Debugger.pause", "Debugger.resume", "Debugger.stepInto",
            "Debugger.stepOut", "Debugger.stepOver", "Debugger.getScriptSource",
            "Debugger.setBreakpoint", "Debugger.setBreakpointByUrl", "Debugger.removeBreakpoint",
            "Debugger.setBreakpointsActive", "Debugger.setPauseOnExceptions", "Debugger.continueToLocation",
            "Page.enable", "Page.disable", "Page.reload", "Page.getResourceContent",
            "DOM.enable", "DOM.disable", "DOM.getDocument", "DOM.requestChildNodes",
            "DOM.querySelector", "DOM.querySelectorAll", "DOM.getOuterHTML", "DOM.setOuterHTML",
            "DOM.resolveNode", "DOM.requestNode", "DOM.focus", "DOM.setAttributeValue",
            "DOM.removeAttribute", "DOM.removeNode", "DOM.getAttributes",
            "CSS.enable", "CSS.disable", "CSS.getComputedStyleForNode",
            "Network.disable", "Network.getResponseBody", "Network.setExtraHTTPHeaders",
            "Console.enable", "Console.disable", "Console.clearMessages");
    private static final Set<String> DIRECT_EVENTS = Set.of(
            "Page.frameAttached", "Page.frameNavigated", "Page.frameDetached", "Page.frameStartedLoading",
            "Page.frameStoppedLoading", "Page.domContentEventFired", "Page.loadEventFired",
            "DOM.documentUpdated", "DOM.setChildNodes", "DOM.childNodeInserted", "DOM.childNodeRemoved",
            "DOM.attributeModified", "DOM.attributeRemoved", "DOM.characterDataModified", "DOM.childNodeCountUpdated",
            "CSS.styleSheetAdded", "CSS.styleSheetRemoved", "CSS.styleSheetChanged", "CSS.mediaQueryResultChanged",
            "Debugger.resumed", "Debugger.breakpointResolved",
            "Network.requestWillBeSent", "Network.responseReceived", "Network.dataReceived",
            "Network.loadingFinished", "Network.loadingFailed");
    private final InspectorSession session;
    private final AtomicInteger exceptions = new AtomicInteger();
    private volatile int executionContext;

    CdpBridge(InspectorSession session) {
        this.session = session;
    }

    CompletableFuture<JsonObject> handle(JsonObject request) {
        JsonObject response = new JsonObject();
        if (request.has("id")) response.add("id", request.get("id").deepCopy());
        if (!request.has("id") || !request.get("id").isJsonPrimitive()
                || !request.getAsJsonPrimitive("id").isNumber()
                || !request.has("method") || !request.get("method").isJsonPrimitive()
                || !request.getAsJsonPrimitive("method").isString()
                || request.has("params") && !request.get("params").isJsonObject()) {
            response.add("error", error(-32600, "Expected {id: number, method: string, params?: object}"));
            return CompletableFuture.completedFuture(response);
        }
        CompletableFuture<JsonObject> result;
        try {
            result = dispatch(request.get("method").getAsString(),
                    request.has("params") ? request.getAsJsonObject("params").deepCopy() : new JsonObject());
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException invalid) {
            result = CompletableFuture.failedFuture(new RpcError(-32602, "Invalid command parameters: " + invalid.getMessage()));
        }
        return result.handle((value, failure) -> {
            if (failure == null) response.add("result", value);
            else response.add("error", protocolError(failure));
            return response;
        });
    }

    private CompletableFuture<JsonObject> dispatch(String method, JsonObject parameters) {
        if (DIRECT.contains(method)) return session.commandAsync(method, parameters);
        return switch (method) {
            case "Browser.getVersion" -> CompletableFuture.completedFuture(JsonParser.parseString("""
                    {"protocolVersion":"1.3","product":"Java-iOS WebKit bridge","revision":"",
                     "userAgent":"Java-iOS","jsVersion":"JavaScriptCore"}
                    """).getAsJsonObject());
            case "Runtime.enable" -> session.commandAsync("Runtime.enable", new JsonObject())
                    .thenCompose(ignored -> session.commandAsync("Console.enable", new JsonObject()));
            case "Runtime.runIfWaitingForDebugger" -> session.commandAsync("Inspector.initialized", parameters);
            case "Runtime.evaluate", "Runtime.callFunctionOn" -> runtime(method, parameters);
            case "Runtime.getProperties" -> {
                yield session.commandAsync(method, parameters).thenApply(result -> {
                    if (result.has("properties")) result.add("result", result.remove("properties"));
                    return result;
                });
            }
            case "Debugger.enable" -> session.commandAsync(method, parameters).thenApply(result -> {
                result.addProperty("debuggerId", session.target().id());
                return result;
            });
            case "Debugger.evaluateOnCallFrame" -> session.commandAsync(method, parameters).thenApply(this::runtimeResult);
            case "Page.getFrameTree" -> session.commandAsync("Page.getResourceTree", new JsonObject()).thenApply(result -> {
                JsonObject tree = new JsonObject();
                tree.add("frameTree", result.get("frameTree"));
                return tree;
            });
            case "Page.navigate" -> {
                if (!parameters.has("url")) throw new IllegalArgumentException("url is required");
                yield session.commandAsync(method, parameters).thenCompose(result -> {
                    if (result.has("frameId")) return CompletableFuture.completedFuture(result);
                    return session.commandAsync("Page.getResourceTree", new JsonObject()).thenApply(tree -> {
                        result.add("frameId", tree.getAsJsonObject("frameTree").getAsJsonObject("frame").get("id"));
                        return result;
                    });
                });
            }
            case "Network.enable" -> {
                if (!parameters.isEmpty()) yield CompletableFuture.failedFuture(new RpcError(-32602, "CDP network buffering options are not implemented"));
                yield session.commandAsync(method, parameters);
            }
            case "Network.setCacheDisabled" -> {
                JsonObject args = new JsonObject();
                args.add("disabled", parameters.get("cacheDisabled"));
                yield session.commandAsync("Network.setResourceCachingDisabled", args);
            }
            default -> CompletableFuture.failedFuture(new RpcError(-32601,
                    "CDP method not implemented: " + method + "; use the /webkit/page/ endpoint for native WebKit commands"));
        };
    }

    private CompletableFuture<JsonObject> runtime(String method, JsonObject parameters) {
        boolean awaitPromise = parameters.has("awaitPromise") && parameters.remove("awaitPromise").getAsBoolean();
        if (parameters.has("throwOnSideEffect") && parameters.get("throwOnSideEffect").getAsBoolean()
                || parameters.has("uniqueContextId") || parameters.has("serializationOptions")) {
            return CompletableFuture.failedFuture(new RpcError(-32602, "This WebKit bridge does not implement these evaluation options"));
        }
        if (parameters.has("silent")) {
            parameters.add("doNotPauseOnExceptionsAndMuteConsole", parameters.remove("silent"));
        }
        if (parameters.has("userGesture")) parameters.add("emulateUserGesture", parameters.remove("userGesture"));
        if (parameters.has("replMode") && parameters.get("replMode").getAsBoolean()
                || parameters.has("allowUnsafeEvalBlockedByCSP") && parameters.get("allowUnsafeEvalBlockedByCSP").getAsBoolean()) {
            return CompletableFuture.failedFuture(new RpcError(-32602, "REPL mode and CSP bypass are not implemented"));
        }
        parameters.remove("replMode");
        parameters.remove("allowUnsafeEvalBlockedByCSP");
        parameters.remove("throwOnSideEffect");
        return session.commandAsync(method, parameters).thenCompose(result -> {
            JsonObject remote = result.getAsJsonObject("result");
            if (awaitPromise && remote != null && remote.has("objectId")
                    && (remote.has("subtype") && remote.get("subtype").getAsString().equals("promise")
                    || remote.has("className") && remote.get("className").getAsString().equals("Promise"))) {
                JsonObject args = new JsonObject();
                args.add("promiseObjectId", remote.get("objectId"));
                if (parameters.has("returnByValue")) args.add("returnByValue", parameters.get("returnByValue"));
                if (parameters.has("generatePreview")) args.add("generatePreview", parameters.get("generatePreview"));
                return session.commandAsync("Runtime.awaitPromise", args).thenApply(this::runtimeResult);
            }
            return CompletableFuture.completedFuture(runtimeResult(result));
        });
    }

    private JsonObject runtimeResult(JsonObject result) {
        if (result.has("wasThrown") && result.remove("wasThrown").getAsBoolean()) {
            JsonObject exception = new JsonObject();
            exception.addProperty("exceptionId", exceptions.incrementAndGet());
            exception.addProperty("text", "JavaScript evaluation threw");
            exception.addProperty("lineNumber", 0);
            exception.addProperty("columnNumber", 0);
            exception.add("exception", result.get("result"));
            result.add("exceptionDetails", exception);
        }
        return result;
    }

    JsonObject event(JsonObject input) {
        if (!input.has("method")) return null;
        JsonObject event = input.deepCopy();
        String method = event.get("method").getAsString();
        JsonObject parameters = event.has("params") ? event.getAsJsonObject("params") : new JsonObject();
        switch (method) {
            case "Target.didCommitProvisionalTarget" -> {
                executionContext = 0;
                event.addProperty("method", "Runtime.executionContextsCleared");
                event.add("params", new JsonObject());
                return event;
            }
            case "Runtime.executionContextCreated" -> {
                JsonObject context = parameters.getAsJsonObject("context");
                executionContext = context.get("id").getAsInt();
                if (!context.has("origin")) context.addProperty("origin", "");
                if (!context.has("name")) context.addProperty("name", "");
                JsonObject auxiliary = new JsonObject();
                if (context.has("isPageContext")) auxiliary.add("isDefault", context.remove("isPageContext"));
                if (context.has("frameId")) auxiliary.add("frameId", context.remove("frameId"));
                context.add("auxData", auxiliary);
                return event;
            }
            case "Runtime.executionContextDestroyed", "Runtime.executionContextsCleared" -> {
                return event;
            }
            case "Console.messageAdded" -> {
                JsonObject message = parameters.getAsJsonObject("message");
                JsonObject args = new JsonObject();
                String type = message.has("type") ? message.get("type").getAsString() : "log";
                if (type.equals("log") && message.has("level")) type = message.get("level").getAsString();
                args.addProperty("type", type);
                JsonArray values = message.has("parameters") ? message.getAsJsonArray("parameters").deepCopy() : new JsonArray();
                if (values.isEmpty() && message.has("text")) {
                    JsonObject text = new JsonObject();
                    text.addProperty("type", "string");
                    text.add("value", message.get("text"));
                    values.add(text);
                }
                args.add("args", values);
                args.addProperty("executionContextId", executionContext);
                args.addProperty("timestamp", message.has("timestamp") ? message.get("timestamp").getAsDouble() * 1000 : System.currentTimeMillis());
                event.addProperty("method", "Runtime.consoleAPICalled");
                event.add("params", args);
                return event;
            }
            case "Debugger.scriptParsed", "Debugger.scriptFailedToParse" -> {
                parameters.addProperty("executionContextId", executionContext);
                if (!parameters.has("hash")) parameters.addProperty("hash", "");
                return event;
            }
            case "Debugger.paused" -> {
                if (parameters.has("callFrames")) {
                    for (JsonElement element : parameters.getAsJsonArray("callFrames")) {
                        JsonObject callFrame = element.getAsJsonObject();
                        if (!callFrame.has("url")) callFrame.addProperty("url", "");
                        if (callFrame.has("scopeChain")) {
                            for (JsonElement scopeElement : callFrame.getAsJsonArray("scopeChain")) {
                                JsonObject scope = scopeElement.getAsJsonObject();
                                if (scope.has("type")) {
                                    String type = scope.get("type").getAsString();
                                    if (type.equals("nestedLexical")) scope.addProperty("type", "block");
                                    else if (type.equals("functionName")) scope.addProperty("type", "closure");
                                }
                            }
                        }
                    }
                }
                return event;
            }
            default -> {
                return DIRECT_EVENTS.contains(method) ? event : null;
            }
        }
    }

    static JsonObject protocolError(Throwable failure) {
        while (failure instanceof CompletionException || failure instanceof java.util.concurrent.ExecutionException) {
            failure = failure.getCause();
        }
        if (failure instanceof RpcError rpc) return error(rpc.code, rpc.getMessage());
        if (failure instanceof WebInspectorException protocol && protocol.protocolError() != null) return protocol.protocolError();
        return error(-32000, failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage());
    }

    static JsonObject error(int code, String message) {
        JsonObject error = new JsonObject();
        error.addProperty("code", code);
        error.addProperty("message", message);
        return error;
    }

    private static final class RpcError extends RuntimeException {
        private final int code;
        private RpcError(int code, String message) {
            super(message);
            this.code = code;
        }
    }
}
