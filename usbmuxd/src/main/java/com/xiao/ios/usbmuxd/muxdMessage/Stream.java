package com.xiao.ios.usbmuxd.muxdMessage;

import com.xiao.ios.usbmuxd.DeviceSSLSocketFactory;
import com.xiao.ios.usbmuxd.DeviceEndpoints;
import com.xiao.ios.usbmuxd.ResourceTracker;
import org.bouncycastle.tls.*;
import org.newsclub.net.unix.AFUNIXSocket;
import org.newsclub.net.unix.AFUNIXSocketAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;

public class Stream implements Closeable {

    private static final Logger logger = LoggerFactory.getLogger(Stream.class);

    private Socket socket;
    private TlsClientProtocol tlsClientProtocol;
    private boolean bypassSSL = false;
    private final long trackerId;
    private boolean closed = false;

    public Stream(Socket socket, String deviceId, String info) {
        if (socket == null){
            throw  new IllegalArgumentException("socket is null");
        }
        this.socket = socket;
        this.trackerId = ResourceTracker.getInstance().checkIn(deviceId, info);
    }

    public Stream(File file, String info) {
        this(file, -1, info);
    }

    public Stream(File file, int port, String info) {
        try {
            AFUNIXSocketAddress endpoint = null;
            if (port > 0) {
                endpoint = AFUNIXSocketAddress.of(file, port);
            } else {
                endpoint = AFUNIXSocketAddress.of(file);
            }

            AFUNIXSocket s = AFUNIXSocket.newInstance();
            s.connect(endpoint);

            this.socket = s;
            this.trackerId = ResourceTracker.getInstance().checkIn(file.getName() + ":" + port, info);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public Stream(String host, int port, String info) throws IOException {
        this(host, port, host + ":" + port, info);
    }

    public Stream(String host, int port, String deviceId, String info) throws IOException {
        this.socket = DeviceEndpoints.connect(host, port);
        this.trackerId = ResourceTracker.getInstance().checkIn(deviceId, info);
    }

    public Socket getSocket() {
        return socket;
    }

    protected void setSocket(Socket socket) {
        this.socket = socket;
    }

    public void write(byte[] bytes) throws IOException {
        getOutputStream().write(bytes);
    }

    public void flush() throws IOException {
        getOutputStream().flush();
    }

    public int read() throws IOException {
        return getInputStream().read();
    }

    public int read(byte[] b) throws IOException {
        return getInputStream().read(b);
    }

    public byte[] readNBytes(int len) throws IOException {
        return getInputStream().readNBytes(len);
    }

    public void enableSSL(DeviceSSLSocketFactory factory) throws IOException {
        if (factory != null) {
            tlsClientProtocol = factory.createSocket(socket);
        } else {
            throw new IOException("DeviceSSLSocketFactory is Null");
        }
    }

    public void bypassSSL(boolean disable) {
        bypassSSL = disable;
    }

    public InputStream getInputStream() throws IOException {
        if (tlsClientProtocol != null && !bypassSSL) {
            return tlsClientProtocol.getInputStream();
        } else {
            return socket.getInputStream();
        }
    }

    public OutputStream getOutputStream() throws IOException {
        if (tlsClientProtocol != null && !bypassSSL) {
            return tlsClientProtocol.getOutputStream();
        } else {
            return socket.getOutputStream();
        }
    }

    @Override
    public void close() throws IOException {
        if (!closed) {
            ResourceTracker.getInstance().checkOut(trackerId);

            try {
                if (tlsClientProtocol != null && !bypassSSL) {
                    tlsClientProtocol.close();
                    tlsClientProtocol = null;
                    socket = null;
                } else if (socket != null) {
                    socket.close();
                    socket = null;
                }
            } catch (Exception e) {
                logger.error("Error during Stream.close().", e);
            }
            closed = true;
        }
    }
}


