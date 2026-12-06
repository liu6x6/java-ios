package com.xiao.ios.lockdown.lockdownService.webinspector;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.dd.plist.NSString;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.rsd.RSDCheckin.RSDCheckinRequest;
import com.xiao.ios.rsd.RSDCheckin.RSDCheckinResponse;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;

import java.io.Closeable;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

/** Owns one service connection; send and receive may run on different threads. */
public interface WebInspectorTransport extends Closeable {
    String SERVICE_NAME = "com.apple.webinspector";
    String RSD_SERVICE_NAME = "com.apple.webinspector.shim.remote";
    int MAX_FRAME_BYTES = 16 * 1024 * 1024;

    void send(NSDictionary message) throws IOException;
    NSDictionary receive() throws IOException;

    static WebInspectorTransport open(MuxdDeviceInfos device) throws IOException, LockdownException, DeviceScreenLockException {
        return open(device, Duration.ofSeconds(15));
    }

    static int timeoutMillis(Duration timeout) {
        long millis = timeout.toMillis();
        if (millis < 1 || millis > 300_000) throw new IllegalArgumentException("Timeout must be 1..300000 milliseconds");
        return (int) millis;
    }

    static WebInspectorTransport open(MuxdDeviceInfos device, Duration timeout) throws IOException, LockdownException, DeviceScreenLockException {
        int millis = timeoutMillis(timeout);
        MuxdClient mux = MuxdDeviceClientFactory.create(device.getUDID(), "WebInspector");
        LockdownClient client = null;
        try {
            mux.getUsbmuxdStream().getSocket().setSoTimeout(millis);
            client = LockdownClient.connect(mux, device);
            client.startService(SERVICE_NAME, device.getUDID(), millis);
            client.getLockdownStream().getRawStream().getSocket().setSoTimeout(0);
            return new PlistTransport(client.getLockdownStream(), client);
        } catch (IOException | LockdownException | DeviceScreenLockException | RuntimeException error) {
            try {
                if (client != null) client.close();
                else mux.close();
            } catch (IOException closeError) {
                error.addSuppressed(closeError);
            }
            if (error instanceof RuntimeException) {
                throw new IOException("Could not start WebInspector; verify device pairing and Web Inspector settings", error);
            }
            throw error;
        }
    }

    static WebInspectorTransport remote(LockdownStream stream) throws IOException, LockdownException, DeviceScreenLockException {
        return remote(stream, Duration.ofSeconds(15));
    }

    static WebInspectorTransport remote(LockdownStream stream, Duration timeout) throws IOException, LockdownException, DeviceScreenLockException {
        int millis = timeoutMillis(timeout);
        try {
            stream.getRawStream().getSocket().setSoTimeout(millis);
            stream.writeLockdownMessage(new RSDCheckinRequest());
            for (String expected : new String[]{RSDCheckinResponse.REQUEST1, RSDCheckinResponse.REQUEST2}) {
                RSDCheckinResponse reply = stream.readLockdownResponse(RSDCheckinResponse.class);
                if (!expected.equals(reply.getRequestName())) throw new IOException("Unexpected WebInspector RSD check-in response");
            }
            stream.getRawStream().getSocket().setSoTimeout(0);
            return new PlistTransport(stream, stream);
        } catch (IOException | LockdownException | DeviceScreenLockException | RuntimeException error) {
            try {
                stream.close();
            } catch (IOException closeError) {
                error.addSuppressed(closeError);
            }
            throw error;
        }
    }

    final class PlistTransport implements WebInspectorTransport {
        private final LockdownStream stream;
        private final Closeable owner;
        private final AtomicBoolean closed = new AtomicBoolean();

        public PlistTransport(LockdownStream stream, Closeable owner) {
            this.stream = java.util.Objects.requireNonNull(stream);
            this.owner = java.util.Objects.requireNonNull(owner);
        }

        @Override
        public synchronized void send(NSDictionary message) throws IOException {
            if (closed.get()) throw new IOException("WebInspector transport is closed");
            byte[] bytes = com.dd.plist.BinaryPropertyListWriter.writeToArray(message);
            if (bytes.length > MAX_FRAME_BYTES) {
                throw new IOException("WebInspector outgoing frame exceeds " + MAX_FRAME_BYTES + " bytes");
            }
            stream.getRawStream().write(ByteBuffer.allocate(4).putInt(bytes.length).array());
            stream.getRawStream().write(bytes);
            stream.getRawStream().flush();
            // webinspectord can leave the last TLS record unread until another frame arrives.
            stream.writePlist(new NSString(" "), true);
        }

        @Override
        public NSDictionary receive() throws IOException {
            byte[] header = stream.getRawStream().readNBytes(4);
            if (header.length != 4) throw new EOFException("WebInspector connection closed during frame header");
            int length = ByteBuffer.wrap(header).getInt();
            if (length <= 0 || length > MAX_FRAME_BYTES) throw new IOException("Invalid WebInspector frame length: " + length);
            byte[] bytes = stream.getRawStream().readNBytes(length);
            if (bytes.length != length) throw new EOFException("Truncated WebInspector plist frame");
            try {
                NSObject value = PropertyListParser.parse(bytes);
                if (value instanceof NSDictionary dictionary) return dictionary;
                throw new IOException("WebInspector frame is not a dictionary");
            } catch (IOException error) {
                throw error;
            } catch (Exception error) {
                throw new IOException("Invalid WebInspector plist", error);
            }
        }

        @Override
        public void close() throws IOException {
            if (!closed.compareAndSet(false, true)) return;
            IOException failure = null;
            try {
                // Interrupt a concurrent TLS read before sending TLS close_notify.
                if (stream.getRawStream().getSocket() != null) stream.getRawStream().getSocket().close();
            } catch (IOException error) {
                failure = error;
            }
            try {
                owner.close();
            } catch (IOException error) {
                if (failure == null) failure = error;
                else failure.addSuppressed(error);
            }
            if (failure != null) throw failure;
        }
    }
}
