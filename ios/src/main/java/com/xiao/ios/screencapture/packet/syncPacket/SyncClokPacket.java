package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.packet.Packet;
import com.xiao.ios.screencapture.packet.PacketException;
import org.javatuples.Triplet;

public class SyncClokPacket extends SyncPacket{

    public static SyncClokPacket NewSyncClokPacketFromBytes(byte[] date) throws PacketException {
        SyncClokPacket packet = new SyncClokPacket();
        Triplet<byte[],Long,Long> triplet = Packet.parseSyncHeader(date, Constance.CLOK);

        packet.setClockRef(triplet.getValue1());
        packet.CorrelationID = triplet.getValue2();

        return packet;
    }


    public byte[] newReply(Long clockRef) {
        return clockRefReply(clockRef, CorrelationID);
    }

    @Override
    public String toString() {
        return String.format("SYNC_CLOK{ClockRef:%s, CorrelationID:%s}",Long.toHexString(clockRef),Long.toHexString(CorrelationID));
    }
}
