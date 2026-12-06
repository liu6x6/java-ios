package com.xiao.ios17.server;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.junit.Assert.*;

public class TunDeviceServerSocketTest {
    @Test
    public void readsHeaderAndPayloadAcrossShortTcpReads() throws Exception {
        byte[] packet = packet(64);
        try (InputStream input = new FilterInputStream(new ByteArrayInputStream(packet)) {
            @Override
            public int read(byte[] bytes, int offset, int length) throws IOException {
                return super.read(bytes, offset, Math.min(length, 3));
            }
        }) {
            assertArrayEquals(packet, TunDeviceServerSocket.readIPv6Packet(input));
            assertNull(TunDeviceServerSocket.readIPv6Packet(input));
        }
    }

    @Test
    public void preservesBoundariesBetweenCoalescedPackets() throws Exception {
        byte[] first = packet(7);
        byte[] second = packet(19);
        byte[] combined = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, combined, first.length, second.length);
        try (InputStream input = new ByteArrayInputStream(combined)) {
            assertArrayEquals(first, TunDeviceServerSocket.readIPv6Packet(input));
            assertArrayEquals(second, TunDeviceServerSocket.readIPv6Packet(input));
            assertNull(TunDeviceServerSocket.readIPv6Packet(input));
        }
    }

    @Test
    public void treatsPayloadLengthAsUnsigned() throws Exception {
        byte[] packet = packet(40000);
        assertArrayEquals(packet, TunDeviceServerSocket.readIPv6Packet(new ByteArrayInputStream(packet)));
    }

    @Test
    public void rejectsTruncatedHeadersAndPayloads() {
        byte[] packet = packet(8);
        assertThrows(EOFException.class, () -> TunDeviceServerSocket.readIPv6Packet(
                new ByteArrayInputStream(Arrays.copyOf(packet, 17))));
        assertThrows(EOFException.class, () -> TunDeviceServerSocket.readIPv6Packet(
                new ByteArrayInputStream(Arrays.copyOf(packet, packet.length - 1))));
    }

    @Test
    public void reportsInvalidPacketsRatherThanLosingStreamAlignment() {
        byte[] packet = packet(8);
        packet[0] = 0x45;
        assertThrows(IOException.class, () -> TunDeviceServerSocket.readIPv6Packet(new ByteArrayInputStream(packet)));
    }

    private static byte[] packet(int payloadLength) {
        byte[] packet = new byte[40 + payloadLength];
        packet[0] = 0x60;
        ByteBuffer.wrap(packet, 4, 2).putShort((short) payloadLength);
        Arrays.fill(packet, 40, packet.length, (byte) 42);
        return packet;
    }
}
