package com.xiao.ios.netstack;

import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.FilterInputStream;
import java.util.Arrays;

import static org.testng.Assert.*;

public class Ipv6PacketsTest {
    @Test
    public void assemblesShortReadsAndUnsignedPayloadLength() throws Exception {
        byte[] packet = new byte[40040];
        packet[0] = 0x60;
        packet[4] = (byte) (40000 >>> 8);
        packet[5] = (byte) 40000;
        InputStream shortReads = new FilterInputStream(new ByteArrayInputStream(packet)) {
            @Override public int read(byte[] buffer, int offset, int length) throws IOException {
                return super.read(buffer, offset, Math.min(7, length));
            }
        };
        assertEquals(Ipv6Packets.read(shortReads, 65575), packet);
    }

    @Test
    public void rejectsTruncationInvalidVersionAndExcessMtu() {
        byte[] packet = new byte[100];
        packet[0] = 0x60;
        packet[5] = 60;
        assertThrows(EOFException.class, () -> Ipv6Packets.read(new ByteArrayInputStream(new byte[0]), 16000));
        assertThrows(EOFException.class, () -> Ipv6Packets.read(new ByteArrayInputStream(Arrays.copyOf(packet, 39)), 16000));
        assertThrows(EOFException.class, () -> Ipv6Packets.read(new ByteArrayInputStream(Arrays.copyOf(packet, 99)), 16000));
        assertThrows(IOException.class, () -> Ipv6Packets.read(new ByteArrayInputStream(packet), 90));
        packet[0] = 0x40;
        assertThrows(IOException.class, () -> Ipv6Packets.read(new ByteArrayInputStream(packet), 16000));
    }
}
