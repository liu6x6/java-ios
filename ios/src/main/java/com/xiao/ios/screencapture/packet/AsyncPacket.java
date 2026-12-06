package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumber;
import com.xiao.ios.screencapture.coreMedia.AudioStreamBasicDescription;
import com.xiao.ios.screencapture.dict.StringKeyDict;
import com.xiao.ios.screencapture.dict.StringKeyEntry;
import org.apache.commons.lang.ArrayUtils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AsyncPacket extends Packet {

    public static byte[] NewAsynHpd1Packet(StringKeyDict stringKeyDict) {
        return newAsynDictPacket(stringKeyDict, Constance.HPD1,Constance.EMPTY_CF_TYPE);
    }

    public static byte[] NewAsynHpa1Packet(StringKeyDict stringKeyDict , long clockRef) {
        return newAsynDictPacket(stringKeyDict,Constance.HPA1,clockRef);
    }

    public static byte[] newAsynDictPacket(StringKeyDict stringKeyDict,int subtypeMarker,long asynTypeHeader) {
        byte[] serialize = StringKeyDict.SerializeStringKeyDict(stringKeyDict);
        int length = serialize.length + 20;
        byte[] header = new byte[20];
        ByteBuffer h = ByteBuffer.allocate(20);
        h.order(ByteOrder.LITTLE_ENDIAN);
        h.putInt(length);
        h.putInt(Constance.ASYN_PACKET_MAGIC);
        h.putLong(asynTypeHeader);
        h.putInt(subtypeMarker);

        byte[] res = ArrayUtils.addAll(header,serialize);
        return res;
    }


    //CreateHpd1DeviceInfoDict creates a dict.StringKeyDict that needs to be sent to the device before receiving a feed

    public static  StringKeyDict CreateHpd1DeviceInfoDict() {
        StringKeyDict resultDict  = new StringKeyDict();

        resultDict.entries.add(new StringKeyEntry("Valeria",true) );
        resultDict.entries.add(new StringKeyEntry("HEVCDecoderSupports444",true));

        StringKeyDict displaySizeDict = new StringKeyDict();
        displaySizeDict.entries.add(new StringKeyEntry("Width", NSNumber.numberFromDouble(1920)));
        displaySizeDict.entries.add(new StringKeyEntry("Height",NSNumber.numberFromDouble(1200)));

        resultDict.entries.add(new StringKeyEntry("DisplaySize",displaySizeDict));

        return resultDict;
    }

    //CreateHpa1DeviceInfoDict creates a dict.StringKeyDict that needs to be sent to the device before receiving a feed
    public static StringKeyDict CreateHpa1DeviceInfoDict() {

        byte[] asbdBytes = AudioStreamBasicDescription.defaultDescription().SerializeAudioStreamBasicDescription();

        StringKeyDict resultDict  = new StringKeyDict();

        resultDict.entries.add(new StringKeyEntry("BufferAheadInterval",NSNumber.numberFromDouble(0.07300000000000001d)));
        resultDict.entries.add(new StringKeyEntry("deviceUID","Valeria"));

        resultDict.entries.add(new StringKeyEntry("ScreenLatency", NSNumber.numberFromDouble(  0.04d)));
        resultDict.entries.add(new StringKeyEntry("formats",asbdBytes));

        resultDict.entries.add(new StringKeyEntry("EDIDAC3Support",NSNumber.numberFromUInt32(0)));
        resultDict.entries.add( new StringKeyEntry("deviceName","Valeria"));

        return resultDict;
    }

}
