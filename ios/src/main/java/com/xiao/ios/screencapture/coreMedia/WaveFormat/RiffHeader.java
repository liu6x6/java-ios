package com.xiao.ios.screencapture.coreMedia.WaveFormat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class RiffHeader {
    public int ChunkID;
    public int ChunkSize;
    public int Format;

    public RiffHeader(int chunkID, int chunkSize, int format) {
        this.ChunkID = chunkID;
        this.ChunkSize = chunkSize;
        this.Format = format;
    }

    public RiffHeader(int size) {
        this.ChunkID = 0x46464952;
        this.ChunkSize = 36 + size;
        this.Format = 0x45564157;
    }


    public byte[]  serialize() {
        ByteBuffer buffer = ByteBuffer.allocate(12);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(ChunkID);
        buffer.putInt(ChunkSize);
        buffer.putInt(Format);
        return buffer.array();
    }


}
