package com.xiao.ios.remote.TunnelPacket;

import java.nio.ByteBuffer;
import java.util.Arrays;

public class TunnelPacketBuf {

    private TunnelPacketBuf() { // Utility
    }

    public static byte[] build(byte[] data) {
        byte[] magic = TunnelPacket.getMagic();
        ByteBuffer buffer = ByteBuffer.allocate(magic.length + 2 + data.length);
        buffer.put(magic);
        buffer.putShort((short) data.length);
        buffer.put(data);
        return buffer.array();
    }

    public static byte[] parse(byte[] data) {
        return Arrays.copyOfRange(data, TunnelPacket.getMagic().length + 2, data.length);
    }
}
