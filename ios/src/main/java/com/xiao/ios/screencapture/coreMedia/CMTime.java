package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.QuickTimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import struct.JavaStruct;
import struct.StructClass;
import struct.StructException;
import struct.StructField;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

@StructClass
public class CMTime {
    @StructField(order = 0)
    public long CMTimeValue;  // in fact it's unsigned long
    @StructField(order = 1)
    public int CMTimeScale; //32
    @StructField(order = 2)
    public int CMTimeFlags; // 32
    @StructField(order = 3)
    public long CMTimeEpoch;

    static Logger logger = LoggerFactory.getLogger(CMTime.class);

    public CMTime() { }

    public CMTime(byte[] data) {
        ByteBuffer bb = ByteBuffer.wrap(data);
        bb.order(ByteOrder.LITTLE_ENDIAN);
        CMTimeValue = bb.getLong();
        CMTimeScale = bb.getInt();
        CMTimeFlags = bb.getInt();
        CMTimeEpoch = bb.getLong();

    }

    public CMTime(long CMTimeValue,int CMTimeScale, int CMTimeFlags, long CMTimeEpoch) {
          this.CMTimeValue = CMTimeValue;
          this.CMTimeScale = CMTimeScale;
          this.CMTimeFlags = CMTimeFlags;
          this.CMTimeEpoch = CMTimeEpoch;
    }

    public CMTime(long CMTimeValue,int CMTimeScale) {
        this.CMTimeValue = CMTimeValue;
        this.CMTimeScale = CMTimeScale;
        this.CMTimeFlags = 0;
        this.CMTimeEpoch = 0;
    }

    public double GetTimeForScale(CMTime newScaleToUse) {
        double scalingFactor = (double)(newScaleToUse.CMTimeScale) / (double) this.CMTimeScale;
        return (this.CMTimeValue * scalingFactor);
    }

    public long Seconds() {
        if (this.CMTimeValue == 0) {
            return 0;
        }
//       for unsign long it's different in java
        long result = Long.divideUnsigned(CMTimeValue, (long) CMTimeScale);
        return result;

    }

    public byte[] serialize()  {
//        if (target.length < Constance.CM_TIME_LENGTH_IN_BYTES) {
//            logger.error("serializing CMTime failed, not enough space in byte slice: {}",target.length);
//            throw new CMTimeException("serializing CMTime failed, not enough space in byte slice:" + target.length);
//        }

        ByteBuffer buffer = ByteBuffer.allocate(24);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        buffer.putLong(this.CMTimeValue);
        buffer.putInt(this.CMTimeScale);
        buffer.putInt(this.CMTimeFlags);
        buffer.putLong(this.CMTimeEpoch);
        return buffer.array();
    }

    //NewCMTimeFromBytes reads a CMTime struct directly from the given byte slice
    public static CMTime NewCMTimeFromBytes(byte[] data) throws QuickTimeException {
        CMTime time = new CMTime();

        try {
            JavaStruct.unpack(time, data, ByteOrder.LITTLE_ENDIAN);
        } catch (StructException e) {
            throw new QuickTimeException("CMTime unpack exception", e);
        }
        return time;
    }

    @Override
    public String toString() {

        String  flags = "";
        switch (CMTimeFlags) {
            case Constance.KCM_TIME_FLAGS_VALID:
                flags  = "KCMTimeFlagsValid";
                break;
            case Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED:
                flags  = "KCMTimeFlagsHasBeenRounded";
                break;
            case Constance.KCM_TIME_FLAGS_POSITIVE_INFINITY:
                flags  = "KCMTimeFlagsPositiveInfinity";
                break;
            case Constance.KCM_TIME_FLAGS_NEGATIVE_INFINITY:
                flags  = "KCMTimeFlagsNegativeInfinity";
                break;
            case Constance.KCM_TIME_FLAGS_INDEFINITE:
                flags  = "KCMTimeFlagsIndefinite";
                break;
            case Constance.KCM_TIME_FLAGS_IMPLIED_VALUE_FLAGS_MASK:
                flags  = "KCMTimeFlagsImpliedValueFlagsMask";
                break;
            default:
                flags = "unknown";
                break;
        }

        return "CMTime {" + "\n " +
                "CMTimeValue=" + CMTimeValue +  ",\n " +
                " CMTimeScale=" + CMTimeScale +  ",\n " +
                " CMTimeFlags=" + flags +  ",\n " +
                " CMTimeEpoch=" + CMTimeEpoch +  "\n " +
                '}';
    }
}
