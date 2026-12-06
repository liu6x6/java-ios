package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.packet.Packet;
import com.xiao.ios.screencapture.packet.PacketException;
import org.javatuples.Triplet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public  class SyncPacket extends Packet implements SyncPacketInterface {
    public long CorrelationID;

    private static Logger logger = LoggerFactory.getLogger(SyncPacket.class);
    public byte[] newReply() {
        logger.error(" need implement in subClss");
      return new byte[0];
    };

    public static SyncPacket NewSyncPacketFromBytes(byte[] data,int magic) throws PacketException {

        SyncPacket packet = new SyncPacket();
        Triplet<byte[], Long, Long> triple = parseSyncHeader(data, magic);
        long clockRef = triple.getValue1();
        long correlationID = triple.getValue2();

        packet.setClockRef(clockRef);
        packet.CorrelationID = correlationID;

        return packet;
    }
}
