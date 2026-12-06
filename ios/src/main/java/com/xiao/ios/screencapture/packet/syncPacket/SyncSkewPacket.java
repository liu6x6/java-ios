package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.packet.PacketException;
import org.javatuples.Triplet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class SyncSkewPacket extends SyncPacket {

    public static SyncSkewPacket NewSyncSkewPacketFromBytes(byte[] data) throws PacketException {
        SyncSkewPacket packet = new SyncSkewPacket();
        Triplet<byte[], Long, Long> triple = parseSyncHeader(data, Constance.SKEW);
        long clockRef = triple.getValue1();
        long correlationID = triple.getValue2();
        packet.setClockRef(clockRef);
        packet.CorrelationID = correlationID;
        return packet;
    }

    public byte[] newReply(double skew) {
        int length = 28;
        ByteBuffer data = ByteBuffer.allocate(length);
        data.order(ByteOrder.LITTLE_ENDIAN);
        data.putInt(length);
        data.putInt(Constance.REPLY_PACKET_MAGIC);
        data.putLong(CorrelationID);
        data.putInt(0);
        data.putDouble(skew);
        return data.array();
    }

    @Override
    public String toString() {
        return String.format("SYNC_SKEW{ClockRef:%s, CorrelationID:%s}",Long.toHexString(this.clockRef),Long.toHexString(CorrelationID));
    }
}
