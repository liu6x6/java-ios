package com.xiao.ios.lockdown.lockdownService.instrument.message;

import struct.JavaStruct;
import struct.StructClass;
import struct.StructException;
import struct.StructField;

import java.io.IOException;
import java.nio.ByteOrder;

@StructClass
public class DTXMessagePayloadHeader implements DTXMessageByteConvertable {

    public static final int STRUCT_SIZE = 16;

    @StructField(order = 0)
    public int flags;           // uint32
    @StructField(order = 1)
    public int auxiliaryLength; // uint32
    @StructField(order = 2)
    public long totalLength;     // uint64

    public static DTXMessagePayloadHeader marshal(byte[] bytes) throws IOException {
        DTXMessagePayloadHeader messageHeader = new DTXMessagePayloadHeader();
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
        return "PayloadHeader : " +
                "   {" + " \n" +
                "   Flags : " + flags + ", \n" +
                "   AuxiliaryLength : " + auxiliaryLength + ",\n" +
                "   TotalPayloadLength : " + totalLength + ",\n" +
                "   }";
    }
}
