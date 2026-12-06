package com.xiao.ios.usbmuxd;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.nio.channels.SocketChannel;
import java.util.concurrent.ConcurrentHashMap;

public final class DeviceEndpoints {
    private static final ConcurrentHashMap<String, Endpoint> ENDPOINTS = new ConcurrentHashMap<>();

    private DeviceEndpoints() {}

    public record Endpoint(InetSocketAddress relay, byte[] token) {
        public Endpoint {
            token = token.clone();
        }
        @Override public byte[] token() { return token.clone(); }
    }

    private static String key(String host) throws IOException {
        return host.indexOf(':') < 0 ? host : InetAddress.getByName(host).getHostAddress();
    }

    public static void register(String host, Endpoint endpoint) throws IOException {
        String key = key(host);
        Endpoint previous = ENDPOINTS.putIfAbsent(key, endpoint);
        if (previous != null && (previous.relay() != null || !ENDPOINTS.replace(key, previous, endpoint))) {
            throw new IOException("Another userspace device tunnel already owns address " + host);
        }
    }

    public static void unregister(String host, Endpoint endpoint) throws IOException {
        ENDPOINTS.replace(key(host), endpoint, new Endpoint(null, new byte[0]));
    }

    public static boolean isUserspace(String host) throws IOException {
        return ENDPOINTS.containsKey(key(host));
    }

    public static Socket connect(String host, int port) throws IOException {
        Socket socket = new Socket(Proxy.NO_PROXY);
        try {
            connect(socket, host, port);
            return socket;
        } catch (IOException e) {
            try { socket.close(); } catch (IOException closeError) { e.addSuppressed(closeError); }
            throw e;
        }
    }

    public static SocketChannel connectChannel(String host, int port) throws IOException {
        SocketChannel channel = SocketChannel.open();
        try {
            connect(channel.socket(), host, port);
            channel.configureBlocking(false);
            return channel;
        } catch (IOException e) {
            try { channel.close(); } catch (IOException closeError) { e.addSuppressed(closeError); }
            throw e;
        }
    }

    private static void connect(Socket socket, String host, int port) throws IOException {
        if (port < 1 || port > 65535) {
            throw new IOException("Invalid device service port: " + port);
        }
        Endpoint endpoint = ENDPOINTS.get(key(host));
        if (endpoint == null) {
            socket.connect(new InetSocketAddress(host, port), 5000);
            return;
        }
        if (endpoint.relay() == null) {
            throw new IOException("Userspace device tunnel is closed: " + host);
        }
        socket.connect(endpoint.relay(), 5000);
        socket.setSoTimeout(10000);
        DataOutputStream output = new DataOutputStream(socket.getOutputStream());
        output.write(endpoint.token());
        output.writeShort(port);
        output.flush();
        if (socket.getInputStream().read() != 0) {
            throw new IOException("Userspace relay could not connect to device service " + host + ":" + port);
        }
        socket.setSoTimeout(0);
    }
}
