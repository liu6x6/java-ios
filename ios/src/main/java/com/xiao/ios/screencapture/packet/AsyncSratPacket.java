package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.coreMedia.CMTime;
import org.javatuples.Pair;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AsyncSratPacket extends Packet{
    public float Rate1;
    public float Rate2;
    public CMTime time;

    public static AsyncSratPacket NewAsynSratPacketFromBytes(byte[] date) throws QuickTimeException, PacketException {
        AsyncSratPacket packet = new AsyncSratPacket();

       Pair<byte[], Long> pair = parseAsyncHeader(date, Constance.SRAT);
       long clockRef = pair.getValue1();
       byte[] remainingBytes = pair.getValue0();
       packet.setClockRef(clockRef);
        ByteBuffer buffer = ByteBuffer.wrap(remainingBytes);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

       float r1 = buffer.getFloat();
       float r2 = buffer.getFloat();
       packet.Rate1 = r1;
       packet.Rate2 = r2;

        int remainingNum = buffer.remaining();
        byte[] body = new byte[remainingNum];
        buffer.get(body);

       CMTime time = CMTime.NewCMTimeFromBytes(body);
       packet.time = time;

       return packet;

    }

    @Override
    public String toString() {

       return String.format("ASYN_SRAT{ClockRef:%s, Rate1:%f, Rate2:%f, Time:%s}",this.clockRef,this.Rate1,this.Rate2,time);

//        return "AsynSratPacket{" +
//                "Rate1=" + Rate1 +
//                ", Rate2=" + Rate2 +
//                ", time=" + time +
//                '}';
    }
}
