package com.xiao.ios.screencapture.packet;

import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.screencapture.common.Constance;
import org.javatuples.Pair;

public class AsyncTbasPacket extends Packet{
    public long SomeOtherRef;

    public static AsyncTbasPacket NewAsynTbasPacketFromBytes(byte[] bytes) throws PacketException {
        AsyncTbasPacket packet = new AsyncTbasPacket() ;
        Pair<byte[], Long> pair = parseAsyncHeader(bytes, Constance.TBAS);
        byte[] remainByte = pair.getValue0();
        Long clockRef = pair.getValue1();
        packet.setClockRef(clockRef);
        packet.SomeOtherRef = ByteArrayUtil.readLong(remainByte,0);
        return packet;
    }

    @Override
    public String toString() {
        return String.format("ASYN_TBAS{ClockRef:%s, UnknownRef:%s}",Long.toHexString( this.clockRef),Long.toHexString(this.SomeOtherRef));
    }
}
