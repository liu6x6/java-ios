package com.xiao.ios.lockdown.lockdownService.instrument.message;

import struct.JavaStruct;
import struct.StructClass;
import struct.StructException;
import struct.StructField;

import java.io.IOException;
import java.nio.ByteOrder;

@StructClass
public class DTXMessageAuxiliaryBlockHeader implements DTXMessageByteConvertable {
    public static final int STRUCT_SIZE = 16;
    public static final int BUFFER_SIZE_VALUE = 0x1F0;

    @StructField(order = 0)
    public long bufferSize;

    @StructField(order = 1)
    public long length;

    public static DTXMessageAuxiliaryBlockHeader marshal(byte[] bytes) throws IOException {
        DTXMessageAuxiliaryBlockHeader messageHeader = new DTXMessageAuxiliaryBlockHeader();
        try {
            JavaStruct.unpack(messageHeader, bytes, ByteOrder.LITTLE_ENDIAN);
        } catch (StructException e) {
            throw new IOException(e);
        }
        return messageHeader;
    }

    @Override
    public byte[] toBytes() throws IOException {
        try {
            return JavaStruct.pack(this, ByteOrder.LITTLE_ENDIAN);
        } catch (StructException e) {
            throw new IOException(e);
        }
    }

    @Override
    public String toString() {
        return "DTXAuxiliaryBlockHeader{" +
                "bufferSize=" + bufferSize +
                ", length=" + length +
                '}';
    }
}
