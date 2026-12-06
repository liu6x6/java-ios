package com.xiao.ios17.server;

import com.sun.jna.LastErrorException;
import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Platform;
import com.sun.jna.Structure;
import com.sun.jna.ptr.IntByReference;
import io.github.isotes.net.tun.io.jna.Darwin;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MacTunDevice implements AutoCloseable {
    private static final int AF_SYSTEM = 32;
    private static final int SYSPROTO_CONTROL = 2;
    private static final int UTUN_OPT_IFNAME = 2;
    private static final int HEADER_SIZE = 4;
    private static final NativeLong CTLIOCGINFO = new NativeLong(0xC0644E03L);

    public interface DarwinNative extends Library {
        int socket(int domain, int type, int protocol) throws LastErrorException;

        // Darwin ARM64 passes ioctl's variadic argument on the stack, not in a register.
        int ioctl(int fd, NativeLong request, Object... args) throws LastErrorException;

        int connect(int fd, Structure address, int length) throws LastErrorException;
        int getsockopt(int fd, int level, int option, Structure value, IntByReference length)
                throws LastErrorException;
        NativeLong read(int fd, byte[] buffer, NativeLong length) throws LastErrorException;
        NativeLong write(int fd, byte[] buffer, NativeLong length) throws LastErrorException;
        int close(int fd) throws LastErrorException;
    }

    private static final class NativeHolder {
        private static final DarwinNative LIBC = Native.load(Platform.C_LIBRARY_NAME, DarwinNative.class);
    }

    private final DarwinNative libc;
    private final int fd;
    private final String name;
    private final int mtu;
    private final AtomicBoolean closed = new AtomicBoolean();

    private MacTunDevice(DarwinNative libc, int fd, String name, int mtu) {
        this.libc = libc;
        this.fd = fd;
        this.name = name;
        this.mtu = mtu;
    }

    public static MacTunDevice open(int id, int mtu) throws IOException {
        return open(id, mtu, NativeHolder.LIBC);
    }

    static MacTunDevice open(int id, int mtu, DarwinNative libc) throws IOException {
        if (id < 0 || id == Integer.MAX_VALUE || mtu <= 0 || mtu > Integer.MAX_VALUE - HEADER_SIZE) {
            throw new IllegalArgumentException("Invalid utun id or MTU");
        }
        int fd = -1;
        String operation = "socket";
        try {
            fd = libc.socket(AF_SYSTEM, 2, SYSPROTO_CONTROL);
            if (fd < 0) {
                throw new IOException("socket returned an invalid descriptor");
            }
            operation = "ioctl(CTLIOCGINFO)";
            Darwin.CtlInfo info = new Darwin.CtlInfo("com.apple.net.utun_control");
            if (libc.ioctl(fd, CTLIOCGINFO, info) != 0) {
                throw new IOException("ioctl failed to query utun control");
            }
            operation = "connect";
            Darwin.SockAddress address = new Darwin.SockAddress(
                    AF_SYSTEM, (short) SYSPROTO_CONTROL, info.id, id + 1);
            if (libc.connect(fd, address, address.size()) != 0) {
                throw new IOException("connect failed to create utun");
            }
            operation = "getsockopt(UTUN_OPT_IFNAME)";
            Darwin.SockName sockName = new Darwin.SockName();
            IntByReference length = new IntByReference(Darwin.SockName.LENGTH);
            if (libc.getsockopt(fd, SYSPROTO_CONTROL, UTUN_OPT_IFNAME, sockName, length) != 0) {
                throw new IOException("getsockopt failed to query utun name");
            }
            int nameLength = length.getValue();
            if (nameLength <= 1 || nameLength > sockName.name.length || sockName.name[nameLength - 1] != 0) {
                throw new IOException("Invalid utun interface name returned by kernel");
            }
            String name = new String(sockName.name, 0, nameLength - 1, StandardCharsets.US_ASCII);
            return new MacTunDevice(libc, fd, name, mtu);
        } catch (LastErrorException | IOException e) {
            IOException failure = new IOException("Opening utun" + id + " failed at " + operation + ": " + e.getMessage(), e);
            if (fd >= 0) {
                try {
                    if (libc.close(fd) != 0) {
                        failure.addSuppressed(new IOException("Closing failed utun descriptor failed"));
                    }
                } catch (LastErrorException closeError) {
                    failure.addSuppressed(closeError);
                }
            }
            throw failure;
        }
    }

    public String getName() {
        return name;
    }

    public byte[] readIPv6Packet() throws IOException {
        byte[] buffer = new byte[mtu + HEADER_SIZE];
        while (true) {
            ensureOpen();
            long length;
            try {
                length = libc.read(fd, buffer, new NativeLong(buffer.length)).longValue();
            } catch (LastErrorException e) {
                throw new IOException("Reading from " + name + " failed: " + e.getMessage(), e);
            }
            if (length == 0) {
                throw new EOFException("End of stream on " + name);
            }
            if (length <= HEADER_SIZE || length > buffer.length) {
                throw new IOException("Invalid utun packet length: " + length);
            }
            if (Byte.toUnsignedInt(buffer[HEADER_SIZE]) >> 4 == 6) {
                return Arrays.copyOfRange(buffer, HEADER_SIZE, (int) length);
            }
        }
    }

    public void write(byte[] packet) throws IOException {
        ensureOpen();
        if (packet.length == 0 || packet.length > Integer.MAX_VALUE - HEADER_SIZE) {
            throw new IOException("Invalid IP packet length: " + packet.length);
        }
        int version = Byte.toUnsignedInt(packet[0]) >> 4;
        if (version != 4 && version != 6) {
            throw new IOException("Unsupported IP version: " + version);
        }
        byte[] buffer = new byte[packet.length + HEADER_SIZE];
        ByteBuffer.wrap(buffer).putInt(version == 6 ? 30 : 2).put(packet);
        try {
            long written = libc.write(fd, buffer, new NativeLong(buffer.length)).longValue();
            if (written != buffer.length) {
                throw new IOException("Incomplete packet write to " + name + ": " + written + "/" + buffer.length);
            }
        } catch (LastErrorException e) {
            throw new IOException("Writing to " + name + " failed: " + e.getMessage(), e);
        }
    }

    private void ensureOpen() throws IOException {
        if (closed.get()) {
            throw new IOException(name + " is closed");
        }
    }

    @Override
    public void close() throws IOException {
        if (closed.compareAndSet(false, true)) {
            try {
                if (libc.close(fd) != 0) {
                    throw new IOException("Closing " + name + " failed");
                }
            } catch (LastErrorException e) {
                throw new IOException("Closing " + name + " failed: " + e.getMessage(), e);
            }
        }
    }
}
