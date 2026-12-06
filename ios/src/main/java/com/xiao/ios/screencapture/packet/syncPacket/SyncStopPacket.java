package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.packet.PacketException;
import org.javatuples.Triplet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class SyncStopPacket extends SyncPacket {

    public static SyncStopPacket NewSyncStopPacketFromBytes(byte[] data) throws PacketException {
        SyncStopPacket packet = new SyncStopPacket();
        Triplet<byte[], Long, Long> triple = parseSyncHeader(data, Constance.STOP);
        long clockRef = triple.getValue1();
        long correlationID = triple.getValue2();
        packet.setClockRef(clockRef);
        packet.CorrelationID = correlationID;
        return packet;
    }

    public byte[] newReply() {
        int length = 24;
        ByteBuffer data = ByteBuffer.allocate(length);
        data.order(ByteOrder.LITTLE_ENDIAN);
        data.putInt(length);
        data.putInt(Constance.REPLY_PACKET_MAGIC);
        data.putLong(CorrelationID);
        data.putInt(0);
        data.putInt(0);
        return data.array();
    }

    @Override
    public String toString() {
        return String.format("SYNC_STOP{ClockRef:%s, CorrelationID:%s}",Long.toHexString(this.clockRef),Long.toHexString(CorrelationID));
    }
}
