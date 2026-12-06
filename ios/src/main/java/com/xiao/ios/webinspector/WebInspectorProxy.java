package com.xiao.ios.webinspector;

import com.google.gson.*;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.websocketx.*;
import io.netty.util.concurrent.GlobalEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Loopback-only discovery and page WebSockets. The caller owns WebInspector. */
public final class WebInspectorProxy implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(WebInspectorProxy.class);
    private final WebInspector inspector;
    private final EventLoopGroup acceptors = new NioEventLoopGroup(1);
    private final EventLoopGroup workers = new NioEventLoopGroup(2);
    private final ChannelGroup channels = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);
    private final ExecutorService tasks = Executors.newVirtualThreadPerTaskExecutor();
    private final Semaphore slots = new Semaphore(32);
    private final AtomicBoolean closed = new AtomicBoolean();
    private final Channel server;
    private final String address;

    public WebInspectorProxy(WebInspector inspector, int port) throws IOException {
        if (port < 0 || port > 65535) throw new IllegalArgumentException("Invalid proxy port");
        this.inspector = java.util.Objects.requireNonNull(inspector);
        try {
            server = new ServerBootstrap().group(acceptors, workers).channel(NioServerSocketChannel.class)
                    .childOption(ChannelOption.WRITE_BUFFER_WATER_MARK, new WriteBufferWaterMark(32 * 1024, 256 * 1024))
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override protected void initChannel(SocketChannel channel) {
                            channels.add(channel);
                            channel.pipeline().addLast(new HttpServerCodec(), new HttpObjectAggregator(1024 * 1024),
                                    new WebSocketFrameAggregator(1024 * 1024), new Handler());
                        }
                    }).bind("127.0.0.1", port).sync().channel();
            address = "127.0.0.1:" + ((InetSocketAddress) server.localAddress()).getPort();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            stopInfrastructure();
            throw new IOException("Interrupted starting WebInspector proxy", error);
        } catch (RuntimeException error) {
            stopInfrastructure();
            throw new IOException("Cannot bind WebInspector proxy", error);
        }
    }

    public URI uri() {
        return URI.create("http://" + address);
    }

    private final class Handler extends SimpleChannelInboundHandler<Object> {
        private final CompletableFuture<InspectorSession> session = new CompletableFuture<>();
        private final AtomicInteger commands = new AtomicInteger();
        private WebSocketServerHandshaker handshaker;
        private volatile CdpBridge bridge;
        private boolean raw;

        @Override
        protected void channelRead0(ChannelHandlerContext context, Object message) throws Exception {
            if (message instanceof FullHttpRequest request) {
                try {
                    http(context, request);
                } catch (IOException error) {
                    logger.warn("WebInspector discovery failed", error);
                    reply(context, HttpResponseStatus.SERVICE_UNAVAILABLE, "{\"error\":\"Device inspector unavailable\"}");
                }
            } else if (message instanceof TextWebSocketFrame text) {
                if (commands.incrementAndGet() > 128) {
                    commands.decrementAndGet();
                    context.writeAndFlush(new CloseWebSocketFrame(1013, "Too many pending commands")).addListener(ChannelFutureListener.CLOSE);
                    return;
                }
                String json = text.text();
                tasks.execute(() -> {
                    try {
                        InspectorSession current = session.get(inspector.timeout().toMillis(), TimeUnit.MILLISECONDS);
                        JsonObject command = JsonParser.parseString(json).getAsJsonObject();
                        JsonObject response;
                        if (raw) response = rawCommand(current, command);
                        else response = bridge.handle(command).get();
                        write(context.channel(), response);
                    } catch (JsonParseException | IllegalStateException invalid) {
                        JsonObject response = new JsonObject();
                        response.add("error", CdpBridge.error(-32700, "Invalid JSON protocol message"));
                        write(context.channel(), response);
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        context.close();
                    } catch (ExecutionException | TimeoutException error) {
                        JsonObject response = new JsonObject();
                        response.add("error", CdpBridge.protocolError(error));
                        write(context.channel(), response);
                    } finally {
                        commands.decrementAndGet();
                    }
                });
            } else if (message instanceof PingWebSocketFrame ping) {
                context.writeAndFlush(new PongWebSocketFrame(ping.content().retain()));
            } else if (message instanceof CloseWebSocketFrame close && handshaker != null) {
                handshaker.close(context.channel(), close.retain());
            } else if (message instanceof BinaryWebSocketFrame) {
                context.writeAndFlush(new CloseWebSocketFrame(1003, "JSON text frames required")).addListener(ChannelFutureListener.CLOSE);
            }
        }

        private JsonObject rawCommand(InspectorSession current, JsonObject request) throws InterruptedException, ExecutionException {
            JsonObject response = new JsonObject();
            if (request.has("id")) response.add("id", request.get("id").deepCopy());
            if (!request.has("id") || !request.has("method") || !request.get("method").isJsonPrimitive()
                    || !request.getAsJsonPrimitive("method").isString()
                    || request.has("params") && !request.get("params").isJsonObject()) {
                response.add("error", CdpBridge.error(-32600, "Expected {id, method, params?: object}"));
                return response;
            }
            try {
                response.add("result", current.commandAsync(request.get("method").getAsString(),
                        request.has("params") ? request.getAsJsonObject("params") : new JsonObject()).get());
            } catch (ExecutionException error) {
                response.add("error", CdpBridge.protocolError(error));
            }
            return response;
        }

        private void http(ChannelHandlerContext context, FullHttpRequest request) throws IOException {
            if (!request.decoderResult().isSuccess()) {
                reply(context, HttpResponseStatus.BAD_REQUEST, "{\"error\":\"Invalid HTTP request\"}");
                return;
            }
            if (!allowed(request)) {
                reply(context, HttpResponseStatus.FORBIDDEN, "{\"error\":\"Host or Origin not allowed\"}");
                return;
            }
            if (!request.method().equals(HttpMethod.GET)) {
                reply(context, HttpResponseStatus.METHOD_NOT_ALLOWED, "{\"error\":\"GET required\"}");
                return;
            }
            String path = new QueryStringDecoder(request.uri()).path();
            if (path.equals("/json/version")) {
                reply(context, HttpResponseStatus.OK, """
                        {"Browser":"Java-iOS WebKit bridge","Protocol-Version":"1.3",
                         "User-Agent":"Java-iOS","WebKit-Version":"device","compatibility":"partial; page endpoints only"}
                        """);
            } else if (path.equals("/json") || path.equals("/json/list") || path.equals("/")) {
                JsonArray targets = new JsonArray();
                for (Target target : inspector.targets()) {
                    if (target.page().isAutomation()) continue;
                    JsonObject item = new JsonObject();
                    String encoded = URLEncoder.encode(target.id(), StandardCharsets.UTF_8);
                    item.addProperty("id", target.id());
                    item.addProperty("type", target.page().isJavaScript() ? "node" : "page");
                    item.addProperty("title", target.page().title());
                    item.addProperty("url", target.page().url());
                    item.addProperty("description", target.application().name());
                    item.addProperty("webSocketDebuggerUrl", "ws://" + address + "/devtools/page/" + encoded);
                    item.addProperty("webKitDebuggerUrl", "ws://" + address + "/webkit/page/" + encoded);
                    item.addProperty("devtoolsFrontendUrl", "devtools://devtools/bundled/inspector.html?ws=" + address + "/devtools/page/" + encoded);
                    targets.add(item);
                }
                reply(context, HttpResponseStatus.OK, targets.toString());
            } else if (path.startsWith("/devtools/page/") || path.startsWith("/webkit/page/")) {
                if (handshaker != null || !HttpHeaderValues.WEBSOCKET.toString().equalsIgnoreCase(request.headers().get(HttpHeaderNames.UPGRADE))) {
                    reply(context, HttpResponseStatus.BAD_REQUEST, "{\"error\":\"WebSocket upgrade required\"}");
                    return;
                }
                raw = path.startsWith("/webkit/page/");
                String id = path.substring(raw ? "/webkit/page/".length() : "/devtools/page/".length());
                try {
                    inspector.target(id);
                } catch (WebInspectorException error) {
                    reply(context, HttpResponseStatus.NOT_FOUND, "{\"error\":\"Unknown target\"}");
                    return;
                }
                if (!slots.tryAcquire()) {
                    reply(context, HttpResponseStatus.SERVICE_UNAVAILABLE, "{\"error\":\"Too many clients\"}");
                    return;
                }
                WebSocketServerHandshakerFactory factory = new WebSocketServerHandshakerFactory(
                        "ws://" + address + request.uri(), null, false, 1024 * 1024);
                handshaker = factory.newHandshaker(request);
                if (handshaker == null) {
                    slots.release();
                    WebSocketServerHandshakerFactory.sendUnsupportedVersionResponse(context.channel());
                    return;
                }
                handshaker.handshake(context.channel(), request).addListener(result -> {
                    if (!result.isSuccess()) {
                        slots.release();
                        context.close();
                    } else tasks.execute(() -> pump(context.channel(), id));
                });
            } else {
                reply(context, HttpResponseStatus.NOT_FOUND, "{\"error\":\"Unknown endpoint\"}");
            }
        }

        private void pump(Channel channel, String target) {
            try (InspectorSession current = inspector.inspect(target)) {
                bridge = new CdpBridge(current);
                session.complete(current);
                while (channel.isActive() && !closed.get()) {
                    JsonObject event = current.pollEvent(Duration.ofMillis(200));
                    if (event != null) {
                        JsonObject translated = raw ? event : bridge.event(event);
                        if (translated != null) write(channel, translated);
                    }
                }
            } catch (IOException | RuntimeException error) {
                session.completeExceptionally(error);
                if (channel.isActive() && !closed.get()) {
                    logger.warn("WebInspector proxy session failed for {}", target, error);
                    channel.writeAndFlush(new CloseWebSocketFrame(1011, "Inspector session failed; see server log"))
                            .addListener(ChannelFutureListener.CLOSE);
                }
            } finally {
                slots.release();
                channel.close();
            }
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
            logger.warn("WebInspector WebSocket/HTTP connection failed", cause);
            context.close();
        }
    }

    private boolean allowed(FullHttpRequest request) {
        String host = request.headers().get(HttpHeaderNames.HOST);
        if (!address.equals(host) && !("localhost:" + uri().getPort()).equals(host)) return false;
        String origin = request.headers().get(HttpHeaderNames.ORIGIN);
        if (origin == null) return true;
        try {
            URI value = URI.create(origin);
            if ((value.getScheme().equals("devtools") || value.getScheme().equals("chrome-devtools"))
                    && "devtools".equals(value.getHost())) return true;
            return "http".equals(value.getScheme()) && value.getPort() == uri().getPort()
                    && ("127.0.0.1".equals(value.getHost()) || "localhost".equals(value.getHost()));
        } catch (IllegalArgumentException | NullPointerException invalid) {
            return false;
        }
    }

    private static void reply(ChannelHandlerContext context, HttpResponseStatus status, String body) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, status, Unpooled.wrappedBuffer(bytes));
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=utf-8");
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, bytes.length);
        response.headers().set(HttpHeaderNames.CACHE_CONTROL, "no-store");
        response.headers().set("X-Content-Type-Options", "nosniff");
        context.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }

    private static void write(Channel channel, JsonObject message) {
        if (!channel.isActive()) return;
        if (!channel.isWritable()) {
            channel.writeAndFlush(new CloseWebSocketFrame(1013, "Client is not consuming messages")).addListener(ChannelFutureListener.CLOSE);
            return;
        }
        channel.writeAndFlush(new TextWebSocketFrame(message.toString()));
    }

    @Override
    public void close() throws IOException {
        if (!closed.compareAndSet(false, true)) return;
        server.close().awaitUninterruptibly();
        channels.close().awaitUninterruptibly();
        tasks.shutdown();
        stopInfrastructure();
        try {
            if (!tasks.awaitTermination(inspector.timeout().toMillis() + 1000, TimeUnit.MILLISECONDS)) {
                tasks.shutdownNow();
                throw new IOException("WebInspector proxy tasks did not stop");
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted closing WebInspector proxy", error);
        }
    }

    private void stopInfrastructure() {
        tasks.shutdown();
        acceptors.shutdownGracefully(0, 1, TimeUnit.SECONDS).awaitUninterruptibly();
        workers.shutdownGracefully(0, 1, TimeUnit.SECONDS).awaitUninterruptibly();
    }
}
