package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.coreMedia.CMSampleBufferException;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.coreMedia.CMSampleBuffer;
import org.javatuples.Pair;

import java.io.IOException;

public class AsyncCmSampleBufPacket extends Packet {

    public CMSampleBuffer cmSampleBuf;

    public AsyncCmSampleBufPacket(long clockRef, CMSampleBuffer cmSampleBuffer) {
        this.setClockRef(clockRef);
        this.cmSampleBuf = cmSampleBuffer;
    }


    public static AsyncCmSampleBufPacket NewAsynCmSampleBufPacketFromBytes(byte[] bytes) throws QuickTimeException, NSNumberException, IOException, CMSampleBufferException, PacketException {
        Pair<Long,CMSampleBuffer> pair = newAsynCmSampleBufferPacketFromBytes(bytes);
        Long clockRef = pair.getValue0();
        CMSampleBuffer sBuf = pair.getValue1();
        return new AsyncCmSampleBufPacket(clockRef,sBuf);
    }

    public static Pair<Long, CMSampleBuffer> newAsynCmSampleBufferPacketFromBytes(byte[] bytes) throws QuickTimeException, NSNumberException, IOException, CMSampleBufferException, PacketException {
        int magic = ByteArrayUtil.readInt(bytes,12);
        Pair<byte[], Long> pair = parseAsyncHeader(bytes,magic);
        long clockRef = pair.getValue1();
        CMSampleBuffer cmSampleBuffer;
        byte[] data = ByteArrayUtil.copyArrayToEnd(bytes,16);
        if (magic == Constance.FEED) {
            cmSampleBuffer = CMSampleBuffer.NewCMSampleBufferFromBytesVideo(data);
        } else {
            cmSampleBuffer = CMSampleBuffer.NewCMSampleBufferFromBytesVideo(data);
        }
        return new Pair<>(clockRef,cmSampleBuffer);
    }




    @Override
    public String toString() {
        return "AsynCmSampleBufPacket{" +
                "ClockRef=" + getClockRef() +
                ", cmSampleBuf=" + cmSampleBuf +
                '}';
    }
}
