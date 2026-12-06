package com.xiao.ios.lockdown.lockdownService.afc;

import struct.StructClass;
import struct.StructField;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

@StructClass
public class AFCHeader {

    public static final int HEADER_SIZE = 40;
    private static final byte[] magicValue = "CFA6LPAA".getBytes();


    private final byte[] magic;
    public long entireLength;

    @StructField(order = 2)
    public long thisLength;

    private long packetNumber;
    public long operation;

    public AFCHeader() {
        this.magic = magicValue;
    }

    // For Request
    public AFCHeader(long packetNumber, long operation, byte[] data, byte[] payload) {
        this.magic = magicValue;
        this.packetNumber = packetNumber;
        this.operation = operation;

        thisLength = AFCHeader.HEADER_SIZE;
        if (data != null) {
            thisLength += data.length;
        }

        entireLength = thisLength;

        if (payload != null) {
            entireLength += payload.length;
        }
    }

    public AFCHeader(long packetNumber, long operation,long thisLength, long entireLength) {
        this.magic = magicValue;
        this.packetNumber = packetNumber;
        this.operation = operation;
        this.thisLength = thisLength;
        this.entireLength = entireLength;

    }

    public static AFCHeader marshal(byte[] bytes) throws IOException {
        AFCHeader message = new AFCHeader();

        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        byte[] magic = new byte[8];
        buffer.get(magic, 0, 8);

        if (!Arrays.equals(magic, magicValue)) {
            throw new IOException("get a wrong Magic value");
        }

        message.entireLength = buffer.getLong();
        message.thisLength = buffer.getLong();
        message.packetNumber = buffer.getLong();
        message.operation = buffer.getLong();

        return message;
    }

    public byte[] unmarshal() {
        ByteBuffer buffer = ByteBuffer.allocate(AFCHeader.HEADER_SIZE);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(magic);
        buffer.putLong(this.entireLength);
        buffer.putLong(this.thisLength);
        buffer.putLong(this.packetNumber);
        buffer.putLong(this.operation);

        return buffer.array();
    }
}
