package com.xiao.ios.screencapture.packet.syncPacket;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumber;
import com.xiao.ios.screencapture.coreMedia.AudioStreamBasicDescription;
import com.xiao.ios.screencapture.dict.StringKeyDict;
import com.xiao.ios.screencapture.dict.StringKeyEntry;
import com.xiao.ios.screencapture.packet.Packet;
import com.xiao.ios.screencapture.packet.PacketException;
import org.apache.commons.lang3.ArrayUtils;
import org.javatuples.Triplet;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class SyncAfmtPacket extends SyncPacket {
    public AudioStreamBasicDescription audioStreamBasicDescription;

    public SyncAfmtPacket(long correlationID, long clockRef) {
        this.CorrelationID = correlationID;
        this.setClockRef(clockRef);
    }

    public static SyncAfmtPacket NewSyncAfmtPacketFromBytes(byte[] data) throws QuickTimeException, PacketException {
        Triplet<byte[],Long,Long> pair = Packet.parseSyncHeader(data, Constance.AFMT);
        byte[] remainData =  pair.getValue0();
        long clockRef = pair.getValue1();
        long collectionId = pair.getValue2();

        SyncAfmtPacket packet = new SyncAfmtPacket(collectionId,clockRef);
        packet.audioStreamBasicDescription = AudioStreamBasicDescription.NewAudioStreamBasicDescriptionFromBytes(remainData);

        return packet;
    }

    @Override
    public byte[] newReply() {
        StringKeyDict responseDict = createResponseDict();
        byte[] dictBytes =  StringKeyDict.SerializeStringKeyDict(responseDict);
        int dictLength = dictBytes.length;
        int length = dictLength + 20;
        ByteBuffer byteBuffer = ByteBuffer.allocate(20);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt(length);
        byteBuffer.putInt(Constance.REPLY_PACKET_MAGIC);
        byteBuffer.putLong(CorrelationID);
        byteBuffer.putInt(0);
        byte[] data = byteBuffer.array();

        return ArrayUtils.addAll(data,dictBytes);
    }

    private StringKeyDict createResponseDict() {
        StringKeyDict response = new StringKeyDict();
        NSNumber errorCode = NSNumber.numberFromUInt32(0);
        String key = "Error";

        StringKeyEntry entry = new StringKeyEntry(key,errorCode);
        response.entries.add(entry);
        return response;
    }

    @Override
    public String toString() {
        return String.format("SYNC_AFMT{ClockRef:%s, CorrelationID:%s, AudioStreamBasicDescription:%s}",Long.toHexString(this.clockRef), Long.toHexString(this.CorrelationID),this.audioStreamBasicDescription);
    }
}
