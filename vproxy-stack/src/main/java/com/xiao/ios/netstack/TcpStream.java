package com.xiao.ios.netstack;

import io.vproxy.base.connection.*;
import io.vproxy.base.util.RingBuffer;
import io.vproxy.vfd.IPPort;

import java.io.Closeable;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TcpStream implements Closeable, ConnectableConnectionHandler {
    private final Ipv6Stack stack;
    private final Semaphore readable = new Semaphore(0);
    private final Semaphore writable = new Semaphore(0);
    private final CompletableFuture<Void> connected = new CompletableFuture<>();
    private ConnectableConnection connection;
    private volatile IOException failure;
    private volatile boolean eof;
    private volatile boolean terminated;
    private final AtomicBoolean closed = new AtomicBoolean();

    public TcpStream(Ipv6Stack stack, String host, int port) throws IOException {
        this.stack = stack;
        try {
            stack.execute(() -> {
                connection = ConnectableConnection.create(new IPPort(host, port),
                        new ConnectionOpts().setFDs(stack.network().fds()).setTimeout(0).setConnectTimeout(5000),
                        RingBuffer.allocate(65536), RingBuffer.allocate(65536));
                stack.eventLoop().addConnectableConnection(connection, null, this);
                return null;
            });
            connected.get(6, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            close();
            throw new InterruptedIOException("Interrupted while connecting to device");
        } catch (ExecutionException | TimeoutException | IOException e) {
            close();
            throw new IOException("Cannot connect to device service " + host + ":" + port, e);
        }
    }

    public int read(byte[] bytes) throws IOException {
        while (true) {
            checkOpen();
            int count = stack.execute(() -> connection.getInBuffer().writeTo(ByteBuffer.wrap(bytes)));
            if (count > 0) {
                return count;
            }
            if (eof) {
                return -1;
            }
            await(readable);
        }
    }

    public void write(byte[] bytes, int length) throws IOException {
        ByteBuffer buffer = ByteBuffer.wrap(bytes, 0, length);
        while (buffer.hasRemaining()) {
            checkOpen();
            if (terminated) {
                throw new IOException("Device TCP connection has terminated");
            }
            int count = stack.execute(() -> connection.getOutBuffer().storeBytesFrom(buffer));
            if (count == 0) {
                await(writable);
            }
        }
    }

    public void shutdownOutput() throws IOException {
        stack.execute(() -> {
            connection.closeWrite();
            return null;
        });
    }

    private void checkOpen() throws IOException {
        if (failure != null) {
            throw failure;
        }
        if (closed.get()) {
            throw new IOException("Device service connection closed");
        }
    }

    private static void await(Semaphore event) throws InterruptedIOException {
        try {
            event.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Interrupted while forwarding device TCP");
        }
    }

    private static void signal(Semaphore event) {
        if (event.availablePermits() == 0) {
            event.release();
        }
    }

    @Override public void connected(ConnectableConnectionHandlerContext ctx) { connected.complete(null); }
    @Override public void readable(ConnectionHandlerContext ctx) { signal(readable); }
    @Override public void writable(ConnectionHandlerContext ctx) { signal(writable); }
    @Override public void remoteClosed(ConnectionHandlerContext ctx) { eof = true; signal(readable); }
    @Override public void closed(ConnectionHandlerContext ctx) {
        eof = true;
        terminated = true;
        connected.completeExceptionally(new IOException("Device closed the TCP connection"));
        signal(readable);
        signal(writable);
    }
    @Override public void removed(ConnectionHandlerContext ctx) { closed(ctx); }
    @Override public void exception(ConnectionHandlerContext ctx, IOException error) {
        failure = error;
        connected.completeExceptionally(error);
        signal(readable);
        signal(writable);
        connection.closeKeepBuffers();
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        connected.completeExceptionally(new IOException("Device connection closed"));
        signal(readable);
        signal(writable);
        if (connection != null) {
            try {
                if (!stack.isClosed()) {
                    stack.execute(() -> {
                        connection.close();
                        connection.getInBuffer().clean();
                        connection.getOutBuffer().clean();
                        return null;
                    });
                }
            } catch (IOException e) {
                if (!stack.isClosed()) {
                    io.vproxy.base.util.Logger.warn(io.vproxy.base.util.LogType.SYS_ERROR,
                            "Cannot close virtual TCP connection", e);
                }
            }
        }
    }
}
