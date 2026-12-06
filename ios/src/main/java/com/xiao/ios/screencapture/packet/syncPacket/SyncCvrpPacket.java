package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.packet.PacketException;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.dict.StringKeyDict;
import com.xiao.ios.screencapture.packet.Packet;
import org.javatuples.Triplet;

import java.io.IOException;

public class SyncCvrpPacket extends SyncPacket{
    public long DeviceClockRef;
    public StringKeyDict Payload;

    public static SyncCvrpPacket NewSyncCvrpPacketFromBytes(byte[] data) throws NSNumberException, QuickTimeException, IOException, PacketException {

        SyncCvrpPacket packet = new SyncCvrpPacket();
        Triplet<byte[], Long, Long> triple = Packet.parseSyncHeader(data, Constance.CVRP);
        byte[] remaindBytes = triple.getValue0();
        long clockRef = triple.getValue1();
        long correlationID = triple.getValue2();
        packet.setClockRef(clockRef);
        packet.CorrelationID = correlationID;

        long deviceClockRef = ByteArrayUtil.readFirstLong(remaindBytes);
        packet.DeviceClockRef = deviceClockRef;
        remaindBytes = ByteArrayUtil.copyArrayToEnd(remaindBytes,8);
        StringKeyDict dict = new StringKeyDict(remaindBytes);
        packet.Payload = dict;
        return packet;
    }

    public byte[] newReply(Long clockRef1) {
        return clockRefReply(clockRef1, CorrelationID);
    }

    @Override
    public String toString() {
        return String.format("SYNC_CVRP{ClockRef:%s, CorrelationID:%s, DeviceClockRef:%s, Payload:%s}",Long.toHexString(clockRef),Long.toHexString(CorrelationID),Long.toHexString(DeviceClockRef),Payload);
    }
}
