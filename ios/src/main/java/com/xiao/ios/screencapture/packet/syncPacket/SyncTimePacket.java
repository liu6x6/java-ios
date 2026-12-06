package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.coreMedia.CMTime;
import com.xiao.ios.screencapture.packet.PacketException;
import org.javatuples.Triplet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class SyncTimePacket extends SyncPacket {

    public static  SyncTimePacket NewSyncTimePacketFromBytes(byte[] data) throws PacketException {

        SyncTimePacket packet = new SyncTimePacket();
        Triplet<byte[], Long, Long> triple = parseSyncHeader(data, Constance.TIME);
        long clockRef = triple.getValue1();
        long correlationID = triple.getValue2();
        packet.setClockRef(clockRef);
        packet.CorrelationID = correlationID;

        return packet;

    }


    public byte[] newReply(CMTime time) {
        byte[] timeData = time.serialize();
        int length = 44;
        ByteBuffer data = ByteBuffer.allocate(length);
        data.order(ByteOrder.LITTLE_ENDIAN);
        data.putInt(length);
        data.putInt(Constance.REPLY_PACKET_MAGIC);
        data.putLong(CorrelationID);
        data.putInt(0);

        data.put(timeData);
        return data.array();
    }

    @Override
    public String toString() {
        return String.format("SYNC_TIME{ClockRef:%s, CorrelationID:%s}",Long.toHexString(this.clockRef),Long.toHexString(CorrelationID));
    }
}
