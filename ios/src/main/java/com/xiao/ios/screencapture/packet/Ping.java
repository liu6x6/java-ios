package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class Ping {

    public static byte[] NewPingPacketAsBytes() {
        ByteBuffer buffer =  ByteBuffer.allocate(16);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        buffer.putInt(Constance.PING_LENGTH);
        buffer.putInt(Constance.PING_PACKET_MAGIC);
        buffer.putLong(Constance.PING_HEADER);

        return buffer.array();
    }
}
