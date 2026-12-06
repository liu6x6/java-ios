package com.xiao.ios.remote;

import com.xiao.ios.netstack.Ipv6Packets;
import com.xiao.ios.netstack.Ipv6Stack;
import com.xiao.ios.netstack.TcpStream;
import com.xiao.ios.usbmuxd.DeviceEndpoints;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

public final class UserspaceTunnel implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(UserspaceTunnel.class);
    private final String peerAddress;
    private final Closeable transport;
    private final Ipv6Stack stack;
    private final ServerSocket relay;
    private final DeviceEndpoints.Endpoint endpoint;
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final Set<TcpStream> connections = ConcurrentHashMap.newKeySet();
    private final ArrayBlockingQueue<byte[]> outgoing = new ArrayBlockingQueue<>(256);
    private final Semaphore slots = new Semaphore(256);
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean failing = new AtomicBoolean();
    private volatile IOException failure;
    private final CompletableFuture<Void> termination = new CompletableFuture<>();
    private Thread writer;
    private Thread reader;
    private Thread acceptor;

    public static String mode() {
        String mode = System.getProperty("java-ios.tunnel.mode", "userspace");
        if (!mode.equals("userspace") && !mode.equals("kernel") && !mode.equals("external")) {
            throw new IllegalArgumentException("java-ios.tunnel.mode must be userspace, kernel or external");
        }
        return mode;
    }

    public static boolean isEnabled() {
        return mode().equals("userspace");
    }

    public UserspaceTunnel(String localAddress, String peerAddress, int mtu,
                           InputStream input, OutputStream output, Closeable transport) throws IOException {
        this.peerAddress = peerAddress;
        this.transport = transport;
        this.relay = new ServerSocket();
        Ipv6Stack createdStack = null;
        DeviceEndpoints.Endpoint createdEndpoint = null;
        try {
            relay.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 128);
            byte[] token = new byte[32];
            new SecureRandom().nextBytes(token);
            createdEndpoint = new DeviceEndpoints.Endpoint(
                    new InetSocketAddress("127.0.0.1", relay.getLocalPort()), token);
            createdStack = new Ipv6Stack(localAddress, peerAddress, mtu, packet -> {
                if (!closed.get() && !outgoing.offer(packet)) {
                    fail(new IOException("Userspace tunnel output queue exhausted"));
                }
            });
            DeviceEndpoints.register(peerAddress, createdEndpoint);
        } catch (IOException | RuntimeException e) {
            relay.close();
            if (createdStack != null) {
                createdStack.close();
            }
            throw e;
        }
        this.stack = createdStack;
        this.endpoint = createdEndpoint;
        writer = Thread.ofVirtual().name("ios-ipv6-write").start(() -> {
            try {
                while (!closed.get()) {
                    byte[] packet = outgoing.take();
                    Ipv6Packets.validate(packet, mtu);
                    output.write(packet);
                    output.flush();
                }
            } catch (IOException e) {
                fail(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                if (!closed.get()) {
                    fail(new InterruptedIOException("Tunnel writer interrupted"));
                }
            }
        });
        reader = Thread.ofVirtual().name("ios-ipv6-read").start(() -> {
            try {
                while (!closed.get()) {
                    stack.inject(Ipv6Packets.read(input, mtu));
                }
            } catch (IOException e) {
                fail(e);
            }
        });
        acceptor = Thread.ofVirtual().name("ios-device-relay").start(this::accept);
        logger.info("Userspace IPv6 tunnel ready: {} -> {}, local relay port {}; no TUN or system route",
                localAddress, peerAddress, relay.getLocalPort());
    }

    public CompletableFuture<Void> termination() {
        return termination;
    }

    private void accept() {
        try {
            while (!closed.get()) {
                Socket socket = relay.accept();
                if (!slots.tryAcquire()) {
                    logger.warn("Userspace device relay connection limit reached");
                    socket.close();
                    continue;
                }
                sockets.add(socket);
                if (closed.get()) {
                    closeSocket(socket);
                    slots.release();
                    break;
                }
                Thread.ofVirtual().name("ios-service-relay").start(() -> forward(socket));
            }
        } catch (IOException e) {
            fail(e);
        }
    }

    private void forward(Socket socket) {
        TcpStream device = null;
        Thread upstream = null;
        try (socket) {
            socket.setSoTimeout(5000);
            DataInputStream input = new DataInputStream(socket.getInputStream());
            byte[] token = input.readNBytes(32);
            if (!MessageDigest.isEqual(token, endpoint.token())) {
                throw new IOException("Userspace relay authentication failed");
            }
            int port = input.readUnsignedShort();
            if (port == 0) {
                throw new IOException("Invalid relay service port");
            }
            device = new TcpStream(stack, peerAddress, port);
            connections.add(device);
            if (closed.get()) {
                throw new IOException("Userspace tunnel closed during device connection");
            }
            socket.getOutputStream().write(0);
            socket.getOutputStream().flush();
            socket.setSoTimeout(0);
            TcpStream connectedDevice = device;
            upstream = Thread.ofVirtual().name("ios-service-tx").start(() -> {
                try {
                    byte[] buffer = new byte[16384];
                    int count;
                    while ((count = input.read(buffer)) >= 0) {
                        connectedDevice.write(buffer, count);
                    }
                    connectedDevice.shutdownOutput();
                } catch (IOException e) {
                    if (!closed.get() && !socket.isClosed()) {
                        logger.debug("Device relay upload ended", e);
                    }
                    connectedDevice.close();
                    closeSocket(socket);
                }
            });
            byte[] buffer = new byte[16384];
            int count;
            while ((count = device.read(buffer)) >= 0) {
                socket.getOutputStream().write(buffer, 0, count);
            }
            socket.shutdownOutput();
            upstream.join();
        } catch (IOException e) {
            if (!closed.get()) {
                logger.debug("Device relay connection ended: {}", e.getMessage());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            sockets.remove(socket);
            if (device != null) {
                connections.remove(device);
                device.close();
            }
            if (upstream != null) {
                upstream.interrupt();
            }
            slots.release();
        }
    }

    private void fail(IOException error) {
        if (!closed.get() && failing.compareAndSet(false, true)) {
            logger.error("Userspace device tunnel failed; closing dependent service connections", error);
            failure = error;
            Thread.ofVirtual().name("ios-tunnel-failure").start(this::close);
        }
    }

    private static void closeSocket(Socket socket) {
        try {
            socket.close();
        } catch (IOException e) {
            logger.warn("Could not close userspace relay socket", e);
        }
    }

    @Override
    public synchronized void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            DeviceEndpoints.unregister(peerAddress, endpoint);
        } catch (IOException e) {
            logger.error("Cannot unregister userspace device endpoint", e);
        }
        try {
            relay.close();
        } catch (IOException e) {
            logger.warn("Cannot close userspace relay listener", e);
        }
        sockets.forEach(UserspaceTunnel::closeSocket);
        connections.forEach(TcpStream::close);
        try {
            transport.close();
        } catch (IOException e) {
            logger.warn("Cannot close device tunnel transport", e);
        }
        if (writer != null) { writer.interrupt(); }
        if (reader != null) { reader.interrupt(); }
        if (acceptor != null) { acceptor.interrupt(); }
        stack.close();
        outgoing.clear();
        if (failure == null) {
            termination.complete(null);
        } else {
            termination.completeExceptionally(failure);
        }
    }
}
