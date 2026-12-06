package com.xiao.ios.lockdown.lockdownService.instrument.message;

import struct.JavaStruct;
import struct.StructClass;
import struct.StructException;
import java.io.IOException;
import java.nio.ByteOrder;

// Send A header before sending an Auxiliary
//
@StructClass
public final class DTXMessageAuxiliaryHeader implements DTXMessageByteConvertable {

    public static final int STRUCT_SIZE = 8;
    public static final int MAGIC_VALUE = 10;
    @struct.StructField(order = 0)
    public int magic;                   // 4
    @struct.StructField(order = 1)
    public int type; // 4

    public static DTXMessageAuxiliaryHeader marshal(byte[] bytes) throws IOException {
        DTXMessageAuxiliaryHeader messageHeader = new DTXMessageAuxiliaryHeader();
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
        return "DTXAuxiliaryHeader{" +
                "magic=" + magic +
                ", type=" + type +
                '}';
    }

    public enum DTXAuxiliaryHeaderType {
        PLIST(2),
        U_INT_32(3),
        TYPE_5(5),   // same with 3
        U_INT_64(6),
        TYPE_4(4),   // same with 6
        TYPE_10(10);   // same with 6

        private final int rawType;

        /*
         * @param rank should be byte
         */
        DTXAuxiliaryHeaderType(int rawType) {
            this.rawType = rawType;
        }

        public int getValue() {
            return rawType;
        }
    }

}