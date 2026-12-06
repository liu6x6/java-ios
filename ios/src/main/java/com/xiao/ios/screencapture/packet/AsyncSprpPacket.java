package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.dict.StringKeyEntry;
import org.javatuples.Pair;

import java.io.IOException;

public class AsyncSprpPacket extends Packet{
    public StringKeyEntry Property;

    public static AsyncSprpPacket NewAsynSprpPacketFromBytes(byte[] bytes) throws NSNumberException, QuickTimeException, IOException, PacketException {
        AsyncSprpPacket packet = new AsyncSprpPacket();
        Pair<byte[],Long> pair = parseAsyncHeader(bytes, Constance.SPRP);
        Long clockRef = pair.getValue1();
        packet.setClockRef(clockRef);
        packet.Property = StringKeyEntry.parseKeyValueEntry(pair.getValue0());
        return packet;
    }

    @Override
    public String toString() {
        return String.format("ASYN_SPRP{ClockRef:%s, Property:{%s:%s}}", Long.toHexString(this.clockRef),this.Property.key,this.Property.value.toString());
    }


}
