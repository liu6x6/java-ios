package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import org.javatuples.Pair;

public class AsyncRelsPacket extends Packet {

    public AsyncRelsPacket() {
        super();
    }

    public AsyncRelsPacket(Long clockRef) {
        setClockRef(clockRef);
    }

    public static AsyncRelsPacket newAsyncRelsPacketFromBytes(byte[] bytes) throws PacketException {
        AsyncRelsPacket packet = new AsyncRelsPacket();
        Pair<byte[], Long> pair = parseAsyncHeader(bytes, Constance.RELS);
        long clockRef = pair.getValue1();
        packet.setClockRef(clockRef);
        return packet;
    }

    @Override
    public String toString() {
        return String.format("ASYN_RELS{ClockRef:%s}", Long.toHexString(this.clockRef));
    }
}
