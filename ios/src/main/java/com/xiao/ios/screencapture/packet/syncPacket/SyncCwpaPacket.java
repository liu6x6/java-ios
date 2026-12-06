package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.packet.Packet;
import com.xiao.ios.screencapture.packet.PacketException;
import com.xiao.ios.util.ByteArrayUtil;
import org.javatuples.Triplet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class SyncCwpaPacket extends SyncPacket {
    public long DeviceClockRef;
    private static Logger logger = LoggerFactory.getLogger(SyncCwpaPacket.class);

    public static SyncCwpaPacket NewSyncCwpaPacketFromBytes(byte[] data) throws PacketException {
        SyncCwpaPacket packet = new SyncCwpaPacket();
        Triplet<byte[], Long, Long> triple = Packet.parseSyncHeader(data, Constance.CWPA);
        byte[] remainBytes = triple.getValue0();
        long clockRef = triple.getValue1();
        if (clockRef != EmptyCFType ){
            logger.error("CWPA packet should have empty CFTypeID for ClockRef but has:%x", clockRef);
            throw new PacketException("CWPA packet should have empty CFTypeID");
        }
        long correlationID = triple.getValue2();
        packet.setClockRef(clockRef);

        packet.CorrelationID = correlationID;
        packet.DeviceClockRef = ByteArrayUtil.readFirstLong(remainBytes);
        return packet;
    }

    public byte[] newReply(Long clockRef1) {
        return clockRefReply(clockRef1, CorrelationID);
    }


    @Override
    public String toString() {
        return String.format("SYNC_CWPA{ClockRef:%s, CorrelationID:%s, DeviceClockRef:%s}",Long.toHexString(clockRef),Long.toHexString(CorrelationID),Long.toHexString(DeviceClockRef) );
    }
}
