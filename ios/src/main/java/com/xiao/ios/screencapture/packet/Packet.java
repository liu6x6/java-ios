package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.NSNumber;
import com.xiao.ios.screencapture.common.Parserutil;
import com.xiao.ios.screencapture.coreMedia.AudioStreamBasicDescription;
import com.xiao.ios.screencapture.dict.StringKeyDict;
import com.xiao.ios.screencapture.dict.StringKeyEntry;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.screencapture.common.Constance;
import org.javatuples.Pair;
import org.javatuples.Triplet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class Packet {

    public static long EmptyCFType = 1L;

    private static final Logger logger = LoggerFactory.getLogger(Packet.class);

    protected long clockRef = 0L;

    public long getClockRef() {
        return clockRef;
    }

    public void setClockRef(long clockRef) {
        this.clockRef = clockRef;
    }



    public Packet() { // Utility
    }

    public static Pair<byte[],Long> parseHeader(byte[] bytes, int packetMagic, int messageMagic) throws PacketException {
        int magic = ByteArrayUtil.readFirstInt(bytes);
        if (magic != packetMagic) {
            logger.error("invalid packet magic 0x{} {} - expectMagic hex 0x{} {}", Integer.toHexString(magic),Parserutil.helperMap.get(magic), Integer.toHexString(packetMagic),Parserutil.helperMap.get(packetMagic));
            throw new PacketException(String.format("invalid packet magic 0x%s - expectMagic hex 0x%s", Integer.toHexString(magic), Integer.toHexString(packetMagic)));
        }
        long clockRef = ByteArrayUtil.readLong(bytes,4);
        int messageType = ByteArrayUtil.readInt(bytes, 12);
        if (messageType != messageMagic) {
            logger.error("invalid packet magic 0x{} {} - packet hex 0x{} {}", Integer.toHexString(magic), Parserutil.helperMap.get(messageType), Integer.toHexString(packetMagic),Parserutil.helperMap.get(messageMagic));
            throw new PacketException(String.format("invalid packet magic 0x%s - packet hex 0x%s", Integer.toHexString(magic), Integer.toHexString(packetMagic)));
        }

        byte[] res = ByteArrayUtil.copyArrayToEnd(bytes,16);
        return new Pair<>(res,clockRef);
    }

    public static Pair<byte[], Long> parseAsyncHeader(byte[] bytes, int messageMagic) throws PacketException {
        return parseHeader(bytes, Constance.ASYN_PACKET_MAGIC, messageMagic);
    }

    public static Triplet<byte[],Long,Long> parseSyncHeader(byte[] data, int messagemagic) throws PacketException {
        Pair<byte[],Long> pair = parseHeader(data,Constance.SYNC_PACKET_MAGIC,messagemagic);
        byte[] remainData = pair.getValue0();
        long clockRef = pair.getValue1();

        long correlationID = ByteArrayUtil.readFirstLong(remainData);
        byte[] res = ByteArrayUtil.copyArrayToEnd(remainData,8);
        return new Triplet<>(res,clockRef,correlationID);

    }

    public static byte[] asyncNeedPacketBytes(long clockRef) {
        int needPacketLength = 20;
        ByteBuffer packet = ByteBuffer.allocate(needPacketLength);
        packet.order(ByteOrder.LITTLE_ENDIAN);
        packet.putInt(needPacketLength);
        packet.putInt(Constance.ASYN_PACKET_MAGIC);
        packet.putLong(clockRef);
        packet.putInt(Constance.NEED);
        return packet.array();
    }

    public byte[] clockRefReply(long clockRef, long correlationID) {
        ByteBuffer data = ByteBuffer.allocate(28);
        data.order(ByteOrder.LITTLE_ENDIAN);
        data.putInt(28);
        data.putInt(Constance.REPLY_PACKET_MAGIC);
        data.putLong(correlationID);
        data.putInt(0);
        data.putLong(clockRef);
        return data.array();
    }


    public static byte[] newAsyncHPD0() {
        int length = 20;
        ByteBuffer byteBuffer = ByteBuffer.allocate(length);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt(length);
        byteBuffer.putInt(Constance.ASYN_PACKET_MAGIC);
        byteBuffer.putLong(Constance.EMPTY_CF_TYPE);
        byteBuffer.putInt(Constance.HPD0);
        return byteBuffer.array();
    }

    public static byte[] newAsyncHPA0(long clockRef) {
        int length = 20 ;
        ByteBuffer byteBuffer = ByteBuffer.allocate(length);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt(length);
        byteBuffer.putInt(Constance.ASYN_PACKET_MAGIC);
        byteBuffer.putLong(clockRef);
        byteBuffer.putInt(Constance.HPA0);

        return byteBuffer.array();
    }

    //CreateHpa1DeviceInfoDict creates a dict.StringKeyDict that needs to be sent to the device before receiving a feed
    public static StringKeyDict createHpa1DeviceInfoDict() {
        byte[] asbdBytes = new byte[56];

        asbdBytes = AudioStreamBasicDescription.defaultDescription().SerializeAudioStreamBasicDescription();

        StringKeyDict resultDict = new StringKeyDict();

        StringKeyEntry stringKeyEntry0 = new  StringKeyEntry("BufferAheadInterval", NSNumber.numberFromDouble(0.07300000000000001));
        StringKeyEntry stringKeyEntry1 = new StringKeyEntry("deviceUID","Valeria");

        StringKeyEntry stringKeyEntry2 = new StringKeyEntry("ScreenLatency",NSNumber.numberFromDouble(0.04d));
        StringKeyEntry stringKeyEntry3 = new StringKeyEntry("formats",asbdBytes);
        StringKeyEntry stringKeyEntry4 = new StringKeyEntry("EDIDAC3Support",NSNumber.numberFromUInt32(0));
        StringKeyEntry stringKeyEntry5 = new StringKeyEntry("deviceName","Valeria");


        resultDict.entries.add(stringKeyEntry0);
        resultDict.entries.add(stringKeyEntry1);
        resultDict.entries.add(stringKeyEntry2);
        resultDict.entries.add(stringKeyEntry3);
        resultDict.entries.add(stringKeyEntry4);
        resultDict.entries.add(stringKeyEntry5);

        return resultDict;

    }
}
