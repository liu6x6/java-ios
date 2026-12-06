package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.util.ByteUtils;
import org.javatuples.Pair;

public class AsyncTjmpPacket extends Packet {
    public byte[] Unknown;

    public static AsyncTjmpPacket NewAsynTjmpPacketFromBytes(byte[] bytes) throws PacketException {
        AsyncTjmpPacket packet = new AsyncTjmpPacket();
        Pair<byte[],Long> pair = parseAsyncHeader(bytes, Constance.TJMP);
        long clockRef = pair.getValue1();
        packet.Unknown = pair.getValue0();
        packet.setClockRef(clockRef);
        return packet;
    }

    @Override
    public String toString() {

       return String.format("ASYN_TJMP{ClockRef:%s, UnknownData:%s}", Long.toHexString(clockRef), ByteUtils.toHexString2(Unknown));
    }
}
