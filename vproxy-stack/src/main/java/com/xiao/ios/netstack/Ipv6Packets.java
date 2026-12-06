package com.xiao.ios.netstack;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

public final class Ipv6Packets {
    private Ipv6Packets() {}

    public static byte[] read(InputStream input, int mtu) throws IOException {
        byte[] header = input.readNBytes(40);
        if (header.length == 0) {
            throw new EOFException("Device tunnel closed");
        }
        if (header.length != 40) {
            throw new EOFException("Truncated IPv6 header");
        }
        if ((header[0] & 0xf0) != 0x60) {
            throw new IOException("Device tunnel did not supply an IPv6 packet");
        }
        int payloadLength = ((header[4] & 0xff) << 8) | (header[5] & 0xff);
        if (40 + payloadLength > mtu) {
            throw new IOException("IPv6 packet exceeds negotiated MTU: " + (40 + payloadLength));
        }
        byte[] packet = Arrays.copyOf(header, 40 + payloadLength);
        int received = input.readNBytes(packet, 40, payloadLength);
        if (received != payloadLength) {
            throw new EOFException("Truncated IPv6 payload");
        }
        return packet;
    }

    public static void validate(byte[] packet, int mtu) throws IOException {
        if (packet.length < 40 || (packet[0] & 0xf0) != 0x60
                || packet.length != 40 + ((packet[4] & 0xff) << 8) + (packet[5] & 0xff)
                || packet.length > mtu) {
            throw new IOException("Invalid IPv6 packet length/version or negotiated MTU exceeded");
        }
    }
}
