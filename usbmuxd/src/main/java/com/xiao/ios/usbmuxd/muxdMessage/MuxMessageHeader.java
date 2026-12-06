package com.xiao.ios.usbmuxd.muxdMessage;

import java.nio.*;

import struct.*;

@StructClass
public final class MuxMessageHeader {
    public static int headerLength = 16;
    // Length 4
    @StructField(order = 0)
    public int length;
    // Length 4
    @StructField(order = 1)
    public int version = 1;
    // Length 4
    @StructField(order = 2)
    public int message;
    // Length 4
    @StructField(order = 3)
    public int tag;

    public MuxMessageHeader() {

    }

    public MuxMessageHeader(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        length = buffer.getInt();
        version = buffer.getInt();
        message = buffer.getInt();
        tag = buffer.getInt();
    }

    public final byte[] toBytes() {
        try {
            byte[] a = JavaStruct.pack(this, ByteOrder.LITTLE_ENDIAN);
        } catch (StructException e) {
            throw new IllegalStateException("Could not convert MuxMessageHeader to byte[]");
        }

        ByteBuffer buffer = ByteBuffer.allocate(headerLength);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(0, length);
        buffer.putInt(4, version);
        buffer.putInt(8, message);
        buffer.putInt(12, tag);
        return buffer.array();
    }
}

