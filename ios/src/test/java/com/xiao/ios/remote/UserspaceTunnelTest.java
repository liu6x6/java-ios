package com.xiao.ios.remote;

import com.xiao.ios.netstack.Ipv6Stack;
import com.xiao.ios.usbmuxd.DeviceEndpoints;
import io.vproxy.base.connection.*;
import io.vproxy.base.util.RingBuffer;
import io.vproxy.base.util.coll.Tuple;
import io.vproxy.vfd.IPPort;
import io.vproxy.vfd.SocketFD;
import org.testng.annotations.Test;

import java.io.*;
import java.net.Socket;
import java.nio.channels.SocketChannel;
import java.util.Random;
import java.util.concurrent.*;

import static org.testng.Assert.*;

public class UserspaceTunnelTest {
    @Test(timeOut = 15000)
    public void startsNettyHttp2OnlyAfterTheUserspaceConnectionIsReady() throws Exception {
        try (Peer peer = new Peer("fd14::1", "fd14::2", false)) {
            CompletableFuture<Void> handshake = new CompletableFuture<>();
            RemoteXPCConnection xpc = new RemoteXPCConnection("fd14::2", 12345) {
                @Override public void handshake(io.netty.channel.Channel channel)
                        throws com.xiao.ios.exceptions.XPCException {
                    try {
                        super.handshake(channel);
                        handshake.complete(null);
                    } catch (com.xiao.ios.exceptions.XPCException | RuntimeException error) {
                        handshake.completeExceptionally(error);
                        throw error;
                    }
                }
            };
            try {
                xpc.connect();
                handshake.get(5, TimeUnit.SECONDS);
            } finally {
                xpc.close();
            }
        }
    }

    @Test(timeOut = 15000)
    public void keepsAnIdleConnectionAliveBeyondTheConnectTimeout() throws Exception {
        try (Peer peer = new Peer("fd15::1", "fd15::2");
             Socket socket = DeviceEndpoints.connect("fd15::2", 12345)) {
            socket.setSoTimeout(5000);
            Thread.sleep(6500);
            socket.getOutputStream().write(42);
            assertEquals(socket.getInputStream().read(), 42);
        }
    }

    @Test(timeOut = 30000)
    public void forwardsRealIpv6TcpWithBackpressureAndHalfClose() throws Exception {
        try (Peer peer = new Peer("fd10::1", "fd10::2")) {
            for (int iteration = 0; iteration < 2; iteration++) {
                try (Socket socket = DeviceEndpoints.connect("fd10:0:0:0:0:0:0:2", 12345)) {
                    socket.setSoTimeout(10000);
                    byte[] payload = new byte[300000];
                    new Random(iteration).nextBytes(payload);
                    CompletableFuture<Void> upload = CompletableFuture.runAsync(() -> {
                        try {
                            socket.getOutputStream().write(payload);
                            socket.shutdownOutput();
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
                    byte[] received = new byte[payload.length];
                    int offset = 0;
                    try {
                        while (offset < received.length) {
                            int count = socket.getInputStream().read(received, offset, received.length - offset);
                            if (count < 0) { break; }
                            offset += count;
                        }
                    } catch (java.net.SocketTimeoutException e) {
                        throw new AssertionError("Received " + offset + "/" + payload.length
                                + ", upload complete=" + upload.isDone() + ", peer="
                                + peer.device.execute(() -> peer.device.network().conntrack.listTcpEntries().stream()
                                .map(entry -> entry + " send=" + entry.sendingQueue.getAckSeq() + "/"
                                        + entry.sendingQueue.getLatestSeq() + " window=" + entry.sendingQueue.getWindow()
                                        + " receive=" + entry.receivingQueue.getReadSeq() + "/"
                                        + entry.receivingQueue.getExpectingSeq()).toList()), e);
                    }
                    assertEquals(offset, payload.length);
                    assertEquals(received, payload);
                    try {
                        assertEquals(socket.getInputStream().read(), -1);
                    } catch (java.net.SocketTimeoutException e) {
                        throw new AssertionError("FIN not forwarded; peer="
                                + peer.device.execute(() -> peer.device.network().conntrack.listTcpEntries().stream()
                                .map(entry -> entry + " send=" + entry.sendingQueue.getAckSeq() + "/"
                                        + entry.sendingQueue.getLatestSeq() + "/" + entry.sendingQueue.getFetchSeq()
                                        + " receive=" + entry.receivingQueue.getReadSeq() + "/"
                                        + entry.receivingQueue.getExpectingSeq()).toList()), e);
                    }
                    upload.get(10, TimeUnit.SECONDS);
                }
            }
            assertFalse(peer.failure.isCompletedExceptionally());
        }
    }

    @Test(timeOut = 20000)
    public void authenticatesChannelsAndPropagatesTunnelEof() throws Exception {
        try (Peer peer = new Peer("fd11::1", "fd11::2")) {
            try (SocketChannel channel = DeviceEndpoints.connectChannel("fd11::2", 12345)) {
                channel.configureBlocking(true);
                Socket socket = channel.socket();
                socket.setSoTimeout(5000);
                socket.getOutputStream().write(new byte[]{1, 2, 3});
                assertEquals(socket.getInputStream().readNBytes(3), new byte[]{1, 2, 3});
                peer.deviceToHost.close();
                try {
                    assertEquals(socket.getInputStream().read(), -1);
                } catch (java.net.SocketException reset) {
                    assertTrue(reset.getMessage().contains("reset") || reset.getMessage().contains("closed"));
                }
                try {
                    peer.tunnel.termination().get(5, TimeUnit.SECONDS);
                    fail("Transport EOF must fail the tunnel");
                } catch (ExecutionException expected) {
                    assertTrue(expected.getCause() instanceof EOFException);
                }
                assertThrows(IOException.class, () -> DeviceEndpoints.connect("fd11::2", 12345));
            }
        }
        try (Peer restarted = new Peer("fd11::1", "fd11::2");
             Socket socket = DeviceEndpoints.connect("fd11::2", 12345)) {
            assertTrue(socket.isConnected());
        }
    }

    @Test(timeOut = 20000)
    public void keepsDevicesIsolatedAndRejectsDuplicateAddresses() throws Exception {
        try (Peer first = new Peer("fd12::1", "fd12::2");
             Peer second = new Peer("fd13::1", "fd13::2");
             Socket one = DeviceEndpoints.connect("fd12::2", 12345);
             Socket two = DeviceEndpoints.connect("fd13::2", 12345)) {
            assertThrows(IOException.class, () -> DeviceEndpoints.register("fd12::2",
                    new DeviceEndpoints.Endpoint(new java.net.InetSocketAddress("127.0.0.1", 1), new byte[32])));
            var relayAddress = one.getRemoteSocketAddress();
            first.tunnel.close();
            try (Socket probe = new Socket(java.net.Proxy.NO_PROXY)) {
                assertThrows(IOException.class, () -> probe.connect(relayAddress, 1000));
            }
            two.setSoTimeout(5000);
            two.getOutputStream().write(42);
            assertEquals(two.getInputStream().read(), 42);
        }
    }

    private static final class Peer implements AutoCloseable {
        final PipedInputStream hostInput = new PipedInputStream(65536);
        final PipedOutputStream deviceToHost = new PipedOutputStream(hostInput);
        final PipedInputStream deviceInput = new PipedInputStream(65536);
        final PipedOutputStream hostToDevice = new PipedOutputStream(deviceInput);
        final ArrayBlockingQueue<byte[]> output = new ArrayBlockingQueue<>(256);
        final CompletableFuture<Void> failure = new CompletableFuture<>();
        final Ipv6Stack device;
        final UserspaceTunnel tunnel;
        final Thread receive;
        final Thread send;
        final ServerSock server;
        volatile boolean closed;

        Peer(String hostAddress, String deviceAddress) throws Exception {
            this(hostAddress, deviceAddress, true);
        }

        Peer(String hostAddress, String deviceAddress, boolean echo) throws Exception {
            device = new Ipv6Stack(deviceAddress, hostAddress, 16000, packet -> {
                if (!output.offer(packet)) {
                    throw new IllegalStateException("Test peer output exhausted");
                }
            });
            server = device.execute(() -> {
                ServerSock listener = ServerSock.create(new IPPort(deviceAddress, 12345), device.network().fds());
                device.eventLoop().addServer(listener, null, new EchoServer(device, echo));
                return listener;
            });
            receive = Thread.ofVirtual().start(() -> {
                try {
                    while (!closed) {
                        device.inject(com.xiao.ios.netstack.Ipv6Packets.read(deviceInput, 16000));
                    }
                } catch (IOException e) {
                    if (!closed) { failure.completeExceptionally(e); }
                }
            });
            send = Thread.ofVirtual().start(() -> {
                try {
                    while (!closed) {
                        deviceToHost.write(output.take());
                        deviceToHost.flush();
                    }
                } catch (IOException | InterruptedException e) {
                    if (!closed) { failure.completeExceptionally(e); }
                }
            });
            tunnel = new UserspaceTunnel(hostAddress, deviceAddress, 16000,
                    hostInput, hostToDevice, () -> {
                        hostInput.close();
                        hostToDevice.close();
                    });
        }

        @Override public void close() throws Exception {
            closed = true;
            tunnel.close();
            deviceInput.close();
            deviceToHost.close();
            receive.interrupt();
            send.interrupt();
            device.execute(() -> { server.close(); return null; });
            device.close();
            receive.join(2000);
            send.join(2000);
        }
    }

    private record EchoServer(Ipv6Stack stack, boolean enabled) implements ServerHandler {
        @Override public void acceptFail(ServerHandlerContext ctx, IOException err) { throw new UncheckedIOException(err); }
        @Override public Tuple<RingBuffer, RingBuffer> getIOBuffers(SocketFD channel) {
            return new Tuple<>(RingBuffer.allocate(65536), RingBuffer.allocate(65536));
        }
        @Override public void removed(ServerHandlerContext ctx) {}
        @Override public void connection(ServerHandlerContext ctx, Connection connection) {
            try {
                stack.eventLoop().addConnection(connection, null, new ConnectionHandler() {
                    private boolean scheduled;
                    private boolean readClosed;
                    private void echo() {
                        if (!enabled) { return; }
                        if (scheduled) { return; }
                        scheduled = true;
                        stack.eventLoop().getSelectorEventLoop().nextTick(() -> {
                            scheduled = false;
                            if (stack.isClosed()) { return; }
                            connection.getInBuffer().writeTo(connection.getOutBuffer());
                            if (readClosed && connection.getInBuffer().used() == 0) {
                                connection.closeWrite();
                            }
                        });
                    }
                    @Override public void readable(ConnectionHandlerContext ctx) { echo(); }
                    @Override public void writable(ConnectionHandlerContext ctx) { echo(); }
                    @Override public void remoteClosed(ConnectionHandlerContext ctx) { readClosed = true; echo(); }
                    @Override public void exception(ConnectionHandlerContext ctx, IOException err) { throw new UncheckedIOException(err); }
                    @Override public void closed(ConnectionHandlerContext ctx) {}
                    @Override public void removed(ConnectionHandlerContext ctx) {}
                });
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
