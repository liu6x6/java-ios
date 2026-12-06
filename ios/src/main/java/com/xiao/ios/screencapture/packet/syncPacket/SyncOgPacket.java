package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.packet.Packet;
import com.xiao.ios.screencapture.packet.PacketException;
import com.xiao.ios.util.ByteArrayUtil;
import org.javatuples.Triplet;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class SyncOgPacket extends SyncPacket {
    public int unknow;

    public static SyncOgPacket NewSyncOgPacketFromBytes(byte[] data) throws PacketException {

        SyncOgPacket packet = new SyncOgPacket();
        Triplet<byte[], Long, Long> triple = Packet.parseSyncHeader(data, Constance.OG);
        byte[] remaindBytes = triple.getValue0();
        long clockRef = triple.getValue1();
        long correlationID = triple.getValue2();

        packet.setClockRef(clockRef);
        packet.CorrelationID = correlationID;

        int unknow = ByteArrayUtil.readFirstInt(remaindBytes);
        packet.unknow = unknow;

        return packet;
    }

    @Override
    public byte[] newReply()  {
        int length = 24;
        ByteBuffer data = ByteBuffer.allocate(length);
        data.order(ByteOrder.LITTLE_ENDIAN);
        data.putInt(length);
        data.putInt(Constance.REPLY_PACKET_MAGIC);
        data.putLong(CorrelationID);
        data.putInt(0);
        return data.array();
    }

    @Override
    public String toString() {
        return  String.format("SYNC_OG{ClockRef:%s, CorrelationID:%s, Unknown:%s}",Long.toHexString(this.clockRef),Long.toHexString(CorrelationID),unknow);
    }
}
