package com.xiao.ios.webinspector;

import com.google.gson.JsonObject;
import java.io.Closeable;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

abstract class ProtocolSession implements Closeable {
    final WebInspector inspector;
    final Target target;
    final String id;
    private record Pending(CompletableFuture<JsonObject> future, String target) {}
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();
    private final BlockingQueue<JsonObject> events = new ArrayBlockingQueue<>(1024);
    private static final JsonObject END = new JsonObject();
    final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean detached = new AtomicBoolean();
    private volatile IOException failure;

    ProtocolSession(WebInspector inspector, Target target, String id) {
        this.inspector = inspector;
        this.target = target;
        this.id = id == null ? UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT) : id;
    }

    final CompletableFuture<JsonObject> request(JsonObject message) {
        CompletableFuture<JsonObject> future = track(message, null);
        if (future.isDone()) return future;
        try {
            inspector.socketSend(this, message);
        } catch (IOException error) {
            future.completeExceptionally(error);
        }
        return future;
    }

    private CompletableFuture<JsonObject> track(JsonObject message, String target) {
        CompletableFuture<JsonObject> future = new CompletableFuture<>();
        Pending entry = new Pending(future, target);
        long number = inspector.nextId();
        message.addProperty("id", number);
        synchronized (pending) {
            if (closed.get()) return CompletableFuture.failedFuture(new IOException("WebInspector session closed", failure));
            if (pending.size() >= 256) return CompletableFuture.failedFuture(new IOException("Too many pending WebInspector commands"));
            pending.put(number, entry);
        }
        future.orTimeout(inspector.timeout().toNanos(), TimeUnit.NANOSECONDS)
                .whenComplete((result, error) -> pending.remove(number, entry));
        return future;
    }

    final CompletableFuture<JsonObject> wrappedRequest(JsonObject inner, String targetId) {
        CompletableFuture<JsonObject> response = track(inner, targetId);
        if (response.isDone()) return response;
        JsonObject parameters = new JsonObject();
        parameters.addProperty("targetId", targetId);
        parameters.addProperty("message", inner.toString());
        request(message("Target.sendMessageToTarget", parameters)).whenComplete((ack, error) -> {
            if (error != null) response.completeExceptionally(error);
        });
        return response;
    }

    public abstract CompletableFuture<JsonObject> commandAsync(String method, JsonObject parameters);

    public final JsonObject command(String method, JsonObject parameters) throws IOException {
        return await(commandAsync(method, parameters));
    }

    public final JsonObject command(String method) throws IOException {
        return command(method, new JsonObject());
    }

    public final String sessionId() {
        return id;
    }

    public final Target target() {
        return target;
    }

    public final boolean isClosed() {
        return closed.get();
    }

    public final JsonObject pollEvent(Duration timeout) throws IOException {
        if (timeout.isNegative()) throw new IllegalArgumentException("Negative event timeout");
        try {
            if (closed.get()) throw new IOException("WebInspector session closed", failure);
            JsonObject event = events.poll(timeout.toNanos(), TimeUnit.NANOSECONDS);
            if (event == END) throw new IOException("WebInspector session closed", failure);
            return event;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted waiting for WebInspector event", error);
        }
    }

    void receive(JsonObject message) throws IOException {
        if (message.has("id")) {
            Pending entry = pending.remove(message.get("id").getAsLong());
            if (entry != null) {
                CompletableFuture<JsonObject> future = entry.future();
                if (message.has("error")) future.completeExceptionally(new WebInspectorException(message.getAsJsonObject("error")));
                else if (message.has("result") && message.get("result").isJsonObject()) future.complete(message.getAsJsonObject("result"));
                else future.completeExceptionally(new IOException("WebInspector response has no result or error"));
            }
        } else {
            event(message);
        }
    }

    final void targetDestroyed(String targetId) {
        pending.values().stream().filter(entry -> targetId.equals(entry.target()))
                .forEach(entry -> entry.future().completeExceptionally(new IOException("WebKit target destroyed: " + targetId)));
    }

    final void event(JsonObject message) throws IOException {
        if (!events.offer(message)) {
            IOException error = new IOException("WebInspector event queue overflow; session closed rather than dropping events");
            fail(error);
            throw error;
        }
    }

    void fail(IOException error) {
        synchronized (pending) {
            if (failure == null) failure = error;
            closed.set(true);
            pending.values().forEach(entry -> entry.future().completeExceptionally(error));
            pending.clear();
            events.clear();
            events.offer(END);
        }
    }

    @Override
    public void close() throws IOException {
        fail(new IOException("WebInspector session closed"));
        if (detached.compareAndSet(false, true)) inspector.detach(this);
    }

    static JsonObject message(String method, JsonObject parameters) {
        JsonObject message = new JsonObject();
        message.addProperty("method", method);
        message.add("params", parameters.deepCopy());
        return message;
    }

    static <T> T await(CompletableFuture<T> future) throws IOException {
        try {
            return future.get();
        } catch (InterruptedException error) {
            future.cancel(false);
            Thread.currentThread().interrupt();
            throw new IOException("WebInspector command interrupted", error);
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (cause instanceof IOException io) throw io;
            if (cause instanceof TimeoutException) throw new java.net.SocketTimeoutException("WebInspector command timed out");
            throw new IOException("WebInspector command failed", cause);
        }
    }
}
