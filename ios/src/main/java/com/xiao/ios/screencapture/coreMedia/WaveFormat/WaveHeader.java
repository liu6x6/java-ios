package com.xiao.ios.screencapture.coreMedia.WaveFormat;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class WaveHeader {


    public static byte[] writeWavDataSubChunkHeader(int length) {
        ByteBuffer byteBuffer = ByteBuffer.allocate(8);
        byteBuffer.order(ByteOrder.BIG_ENDIAN);
        byteBuffer.putInt(0x64617461);  //0x64617461 BIG_ENDIAN 0x61746164
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt(length);
        // write little_endia for the
        return byteBuffer.array();

    }

    public static void writeWavHeader(int length, File wavFile) throws IOException {
        byte[] headerBytes = getWavHeaderBytes(length);
        // write body to the head of the file
        try (RandomAccessFile raf = new RandomAccessFile(wavFile, "rw")) {
            raf.seek(0);  // Move to the start of the file
            raf.write(headerBytes);
        }
    }

    public static byte[] getWavHeaderBytes(int length) throws IOException {
//        ByteBuffer byteBuffer = ByteBuffer.allocate(100);

//        byteBuffer.order(ByteOrder.BIG_ENDIAN);
//        RiffHeader riffHeader =  new RiffHeader(length);
//
//        byte[] riff =  riffHeader.serialize();
//
//        byteBuffer.put(riff);
//        FmtSubChunk fmtSubChunk = new FmtSubChunk();
//
//        byte[] fmtSubByte = fmtSubChunk.serialize();
//        byteBuffer.put(fmtSubByte);
//
//        byte[] d3 = writeWavDataSubChunkHeader(length);
//        byteBuffer.put(d3);

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        RiffHeader riffHeader =  new RiffHeader(length);
        byte[] riff =  riffHeader.serialize();
        buffer.write(riff);

        FmtSubChunk fmtSubChunk = new FmtSubChunk();
        byte[] fmtSubByte = fmtSubChunk.serialize();
        buffer.write(fmtSubByte);

        byte[] d3 = writeWavDataSubChunkHeader(length);
        buffer.write(d3);


        return buffer.toByteArray();
    }
}
