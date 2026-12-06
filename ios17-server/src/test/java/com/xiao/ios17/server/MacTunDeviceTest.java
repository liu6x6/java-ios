package com.xiao.ios17.server;

import com.sun.jna.LastErrorException;
import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Platform;
import com.sun.jna.Structure;
import com.sun.jna.ptr.IntByReference;
import io.github.isotes.net.tun.io.jna.Darwin;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class MacTunDeviceTest {
    @Test
    public void queriesRealMacKernelThroughVariadicIoctlWithoutCreatingInterface() {
        assumeTrue(Platform.isMac());
        MacTunDevice.DarwinNative libc = Native.load(Platform.C_LIBRARY_NAME, MacTunDevice.DarwinNative.class);
        int fd = libc.socket(32, 2, 2);
        assertTrue(fd >= 0);
        try {
            Darwin.CtlInfo info = new Darwin.CtlInfo("com.apple.net.utun_control");
            assertEquals(0, libc.ioctl(fd, new NativeLong(0xC0644E03L), info));
            assertTrue(info.id > 0);
        } finally {
            assertEquals(0, libc.close(fd));
        }
    }

    @Test
    public void createsRequestedInterfaceThroughVariadicIoctl() throws Exception {
        FakeNative libc = new FakeNative();
        try (MacTunDevice device = MacTunDevice.open(20, 16000, libc)) {
            assertEquals("utun20", device.getName());
            assertEquals(21, libc.unit);
        }
        assertEquals(1, libc.closeCount);
    }

    @Test
    public void releasesDescriptorAndPreservesErrnoWhenOpeningFails() {
        FakeNative libc = new FakeNative();
        libc.ioctlError = new LastErrorException(2);
        IOException failure = assertThrows(IOException.class, () -> MacTunDevice.open(20, 16000, libc));
        assertTrue(failure.getMessage().contains("ioctl(CTLIOCGINFO)"));
        assertSame(libc.ioctlError, failure.getCause());
        assertEquals(1, libc.closeCount);
        assertEquals(0, libc.unit);
    }

    @Test
    public void releasesDescriptorWhenRequestedInterfaceIsBusy() {
        FakeNative libc = new FakeNative();
        libc.connectError = new LastErrorException(16);
        IOException failure = assertThrows(IOException.class, () -> MacTunDevice.open(20, 16000, libc));
        assertTrue(failure.getMessage().contains("connect"));
        assertSame(libc.connectError, failure.getCause());
        assertEquals(1, libc.closeCount);
    }

    @Test
    public void stripsUtunHeaderAndReadsFullMtuWhileSkippingIpv4() throws Exception {
        FakeNative libc = new FakeNative();
        byte[] ipv6 = new byte[16000];
        ipv6[0] = 0x60;
        ipv6[ipv6.length - 1] = 42;
        libc.packets.add(new byte[]{0, 0, 0, 2, 0x45});
        byte[] framed = new byte[ipv6.length + 4];
        framed[3] = 30;
        System.arraycopy(ipv6, 0, framed, 4, ipv6.length);
        libc.packets.add(framed);
        try (MacTunDevice device = MacTunDevice.open(20, 16000, libc)) {
            assertArrayEquals(ipv6, device.readIPv6Packet());
            assertEquals(16004, libc.readLength);
        }
    }

    @Test
    public void addsAddressFamilyHeaderAndRejectsPartialWrites() throws Exception {
        FakeNative libc = new FakeNative();
        try (MacTunDevice device = MacTunDevice.open(20, 16000, libc)) {
            device.write(new byte[]{0x60, 1, 2});
            assertArrayEquals(new byte[]{0, 0, 0, 30, 0x60, 1, 2}, libc.written);
            device.write(new byte[]{0x45, 3});
            assertArrayEquals(new byte[]{0, 0, 0, 2, 0x45, 3}, libc.written);
            libc.partialWrite = true;
            assertThrows(IOException.class, () -> device.write(new byte[]{0x60}));
        }
    }

    @Test
    public void reportsShortReadsAndDoesNotReuseClosedDescriptor() throws Exception {
        FakeNative libc = new FakeNative();
        MacTunDevice device = MacTunDevice.open(20, 16000, libc);
        libc.packets.add(new byte[]{0, 0, 0, 30});
        assertThrows(IOException.class, device::readIPv6Packet);
        device.close();
        device.close();
        assertEquals(1, libc.closeCount);
        assertThrows(IOException.class, device::readIPv6Packet);
        assertThrows(IOException.class, () -> device.write(new byte[]{0x60}));
    }

    private static class FakeNative implements MacTunDevice.DarwinNative {
        private final Queue<byte[]> packets = new ArrayDeque<>();
        private LastErrorException ioctlError;
        private LastErrorException connectError;
        private int unit;
        private int closeCount;
        private int readLength;
        private byte[] written;
        private boolean partialWrite;

        @Override
        public int socket(int domain, int type, int protocol) {
            return 12;
        }

        @Override
        public int ioctl(int fd, NativeLong request, Object... args) {
            if (ioctlError != null) {
                throw ioctlError;
            }
            assertEquals(0xC0644E03L, request.longValue());
            assertEquals(1, args.length);
            ((Darwin.CtlInfo) args[0]).id = 5;
            return 0;
        }

        @Override
        public int connect(int fd, Structure address, int length) {
            if (connectError != null) {
                throw connectError;
            }
            Darwin.SockAddress sockAddress = (Darwin.SockAddress) address;
            assertEquals(5, sockAddress.reserved[0]);
            unit = sockAddress.reserved[1];
            return 0;
        }

        @Override
        public int getsockopt(int fd, int level, int option, Structure value, IntByReference length) {
            byte[] name = ("utun" + (unit - 1)).getBytes(StandardCharsets.US_ASCII);
            System.arraycopy(name, 0, ((Darwin.SockName) value).name, 0, name.length);
            length.setValue(name.length + 1);
            return 0;
        }

        @Override
        public NativeLong read(int fd, byte[] buffer, NativeLong length) {
            readLength = length.intValue();
            byte[] packet = packets.remove();
            System.arraycopy(packet, 0, buffer, 0, packet.length);
            return new NativeLong(packet.length);
        }

        @Override
        public NativeLong write(int fd, byte[] buffer, NativeLong length) {
            written = Arrays.copyOf(buffer, buffer.length);
            return new NativeLong(length.longValue() - (partialWrite ? 1 : 0));
        }

        @Override
        public int close(int fd) {
            closeCount++;
            return 0;
        }
    }
}
