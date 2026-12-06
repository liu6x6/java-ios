package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.QuickTimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import struct.StructClass;
import struct.StructField;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

@StructClass
public class AudioStreamBasicDescription {

    private static Logger logger = LoggerFactory.getLogger(AudioStreamBasicDescription.class);

    //AudioFormatIDLpcm is the CoreMedia MediaID for LPCM
    public static int AudioFormatIDLpcm = 0x6C70636D;

    @StructField(order = 0)
    private double sampleRate;  // need double as java
    @StructField(order = 1)
    private int formatID;
    @StructField(order = 1)
    private int formatFlags;
    @StructField(order = 1)
    private int bytesPerPacket;
    @StructField(order = 1)
    private int framesPerPacket;
    @StructField(order = 1)
    private int bytesPerFrame ;
    @StructField(order = 1)
    private int channelsPerFrame;
    @StructField(order = 1)
    private int bitsPerChannel;
    @StructField(order = 1)
    private int reserved;

    public int getFormatFlags() {
        return formatFlags;
    }

    public void setFormatFlags(int formatFlags) {
        this.formatFlags = formatFlags;
    }

    private  AudioStreamBasicDescription(){

    }

    public AudioStreamBasicDescription(int formatFlags,int bytesPerPacket,int framesPerPacket,int bytesPerFrame,
                                       int channelsPerFrame, int bitsPerChannel,int reserved,float sampleRate,
                                       int formatID) {
        this.sampleRate = sampleRate;
        this.formatFlags = formatFlags;
        this.bytesPerPacket = bytesPerPacket;
        this.framesPerPacket = framesPerPacket;
        this.bytesPerFrame = bytesPerFrame;
        this.channelsPerFrame = channelsPerFrame;
        this.bitsPerChannel = bitsPerChannel;
        this.reserved = reserved;
        this.formatID = formatID;
    }


    public static AudioStreamBasicDescription defaultDescription() {
        return new AudioStreamBasicDescription(12, 4,   1,  4,   2,   16,   0,
                 48000,AudioFormatIDLpcm);
    }

//    // read all of the date from byte
//    public static AudioStreamBasicDescription create(byte[] bytes) throws QuickTimeException {
//        AudioStreamBasicDescription audioStreamBasicDescription = new AudioStreamBasicDescription();
//        try {
//            JavaStruct.unpack(audioStreamBasicDescription, bytes, ByteOrder.LITTLE_ENDIAN);
//        } catch (StructException e) {
//            throw new QuickTimeException("AudioStreamBasicDescription unpack exception", e);
//        }
//        return audioStreamBasicDescription;
//    }

    //NewAudioStreamBasicDescriptionFromBytes reads AudioStreamBasicDescription from bytes
    public static  AudioStreamBasicDescription NewAudioStreamBasicDescriptionFromBytes(byte[] data) throws QuickTimeException {
        if (data.length < 56) {
            logger.warn("byte length is less than 56");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);

        AudioStreamBasicDescription asbd = new AudioStreamBasicDescription();
        asbd.sampleRate = buffer.getDouble();
        asbd.formatID = buffer.getInt();
        asbd.formatFlags = buffer.getInt();
        asbd.bytesPerPacket = buffer.getInt();
        asbd.framesPerPacket = buffer.getInt();
        asbd.bytesPerFrame = buffer.getInt();
        asbd.channelsPerFrame = buffer.getInt();
        asbd.bitsPerChannel = buffer.getInt();
        asbd.reserved = buffer.getInt();

        return asbd;
    }

    public byte[] SerializeAudioStreamBasicDescription() {
        ByteBuffer buffer = ByteBuffer.allocate(32+24); // 56
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        buffer.putDouble(sampleRate);   // 8

        buffer.putInt(AudioFormatIDLpcm);
        buffer.putInt(formatFlags);
        buffer.putInt(bytesPerPacket);
        buffer.putInt(framesPerPacket);
        buffer.putInt(bytesPerFrame);
        buffer.putInt(channelsPerFrame);
        buffer.putInt(bitsPerChannel);
        buffer.putInt(reserved);

        buffer.putDouble(sampleRate);   // 8
        buffer.putDouble(sampleRate);   // 8

        return buffer.array();
    }

    @Override
    public String toString() {
        return "AudioStreamBasicDescription { " + "\n" +
                "sampleRate=" + sampleRate +  ",\n" +
                "formatID=" + formatID +  ",\n" +
                "formatFlags=" + formatFlags +  ",\n" +
                "bytesPerPacket=" + bytesPerPacket + ",\n" +
                "framesPerPacket=" + framesPerPacket +  ",\n" +
                "bytesPerFrame=" + bytesPerFrame +  ",\n" +
                "channelsPerFrame=" + channelsPerFrame +  ",\n" +
                "bitsPerChannel=" + bitsPerChannel +  ",\n" +
                "reserved=" + reserved +  ",\n" +
                '}';
    }
}
