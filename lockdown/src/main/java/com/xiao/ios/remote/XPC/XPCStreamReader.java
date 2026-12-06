package com.xiao.ios.remote.XPC;

import com.xiao.ios.exceptions.XPCInvalidTypeException;
import com.xiao.ios.exceptions.XPCInvalidValueException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

class XPCStreamReader {
    private static final byte[] NULL_TERMINATED = { 0x00 };
    private final ByteBuffer bytes;
    public XPCStreamReader(byte[] bytes) {
        this.bytes = ByteBuffer.wrap(bytes);
    }

    byte[] readBytes(int length) {
        var alignedLength = XPCUtilities.roundUp(length, 4);
        byte[] read = new byte[alignedLength];
        this.bytes.order(ByteOrder.LITTLE_ENDIAN).get(read, 0,  alignedLength);
        return Arrays.copyOf(read, length);
    }

    int readInt32() {
        return this.bytes.order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    long readInt64() {
        return this.bytes.order(ByteOrder.LITTLE_ENDIAN).getLong();
    }

    double readDouble() {
        return this.bytes.order(ByteOrder.BIG_ENDIAN).getDouble();
    }

    String readAlignedStringLength(int length) {
        var alignedLength = XPCUtilities.roundUp(length, 4);
        return new String(readBytes(alignedLength), StandardCharsets.UTF_8).trim();
    }

    XPCStreamReader readStream(int length) throws XPCInvalidValueException {
        if (length % 4 != 0) {
            throw new XPCInvalidValueException("Expected stream length to be a multiple of 4");
        }
        return new XPCStreamReader(this.readBytes(length));
    }

    String readDictionaryKey() {
        var position = find(NULL_TERMINATED);
        return readAlignedStringLength(position + 1);
    }

    XPCType readType() throws XPCInvalidTypeException {
        int type = readInt32();
        return XPCType.from(type);
    }

    private int find(byte[] target) {
        int pos = -1;

        for (int i = 0; i < bytes.remaining() - target.length + 1; i++) {
            boolean found = true;

            for (int j = 0; j < target.length; j++) {
                if (bytes.get(bytes.position() + i + j) != target[j]) {
                    found = false;
                    break;
                }
            }

            if (found) {
                pos = i;
                break;
            }
        }

        return pos;
    }
}