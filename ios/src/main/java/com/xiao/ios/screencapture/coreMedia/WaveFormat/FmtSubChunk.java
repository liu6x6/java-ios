package com.xiao.ios.screencapture.coreMedia.WaveFormat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class FmtSubChunk {

    public  int SubChunkID;
    public  int SubChunkSize;
    public  short AudioFormat;
    public  short NumChannels;
    public  int SampleRate ;
    public  int ByteRate;
    public  short BlockAlign;
    public  short BitsPerSample;

    public  FmtSubChunk() {
        this.SubChunkID = 0x20746d66;
        this.SubChunkSize = 16;
        this.AudioFormat = 1;
        this.NumChannels = 2;
        this.SampleRate = 48000;
        this.BitsPerSample = 16;
        this.ByteRate = SampleRate * (int) NumChannels * (int) BitsPerSample / 8;
        this.BlockAlign = (short) (NumChannels * ( BitsPerSample / (short) 8));
    }

    public byte[] serialize() {
        ByteBuffer buffer = ByteBuffer.allocate(24);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(SubChunkID);
        buffer.putInt(SubChunkSize);

        buffer.putShort(AudioFormat);
        buffer.putShort(NumChannels);
        buffer.putInt(SampleRate);
        buffer.putInt(ByteRate);
        buffer.putShort(BlockAlign);
        buffer.putShort(BitsPerSample);

        return buffer.array();
    }

}
