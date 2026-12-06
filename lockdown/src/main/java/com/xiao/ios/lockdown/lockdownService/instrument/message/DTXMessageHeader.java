package com.xiao.ios.lockdown.lockdownService.instrument.message;

//struct DTXMessageHeader
//        {
//        uint32 magic;
//        uint32 cb;
//        uint16 fragmentId;
//        uint16 fragmentCount;
//        uint32 length;
//        uint32 identifier;
//        uint32 conversationIndex;
//        uint32 channelCode;
//        uint32 expectsReply;
//};


//public static final int headerSize = 16;

import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import struct.JavaStruct;
import struct.StructClass;
import struct.StructException;
import struct.StructField;

import java.io.IOException;
import java.nio.ByteOrder;

@StructClass
public final class DTXMessageHeader {

    public static final int MAGIC_VALUE = 0x1f3d5b79;
    public static final int CB_VALUE = 0x20;
    public static final int STRUCT_SIZE = 32;

    @StructField(order = 0)
    public int magic = 0;             // 32
    @StructField(order = 1)
    public int cb = 0x20;             //  always 0x20=32 which is this DTXMessageHeader's length
    @StructField(order = 2)
    public short fragmentIndex = 0;      // 16
    @StructField(order = 3)
    public short fragmentCount = 1;      // 16
    @StructField(order = 4)
    public int length = 0;                  // message length
    @StructField(order = 5)
    public int identifier = 0;              // 32
    @StructField(order = 6)
    public int conversationIndex = 0;       // 32
    @StructField(order = 7)
    public int channelCode = 0;             // 32
    @StructField(order = 8)
    public int expectsReply = 0;            // 32


    public DTXMessageHeader() {
        this(false);
    }

    public DTXMessageHeader(boolean isRequest) {
        if (isRequest) {
            magic = MAGIC_VALUE;
            cb = CB_VALUE;
        }
    }

    public static DTXMessageHeader createEmpty() {
        DTXMessageHeader header = new DTXMessageHeader();
        header.magic = MAGIC_VALUE;
        header.cb = STRUCT_SIZE;
        header.fragmentIndex = 0;
        header.fragmentCount = 1;
        header.length = 16;
//        header.identifier = 0; // or ++
//        header.conversationIndex = 1;
//        header.channelCode = 1;
        header.expectsReply = 0;
        return header;
    }

    public static DTXMessageHeader marshal(byte[] bytes) throws IOException, InstrumentsException {
        DTXMessageHeader messageHeader = new DTXMessageHeader(false);
        try {
            JavaStruct.unpack(messageHeader, bytes, ByteOrder.LITTLE_ENDIAN);
        } catch (StructException e) {
            throw new InstrumentsException("header unpack exception", e);
        }

        if (messageHeader.magic != MAGIC_VALUE) {
            throw new IOException("magic should be " + MAGIC_VALUE);
        }

        if (messageHeader.cb != CB_VALUE) {
            throw new IOException("cb should be " + CB_VALUE);
        }

        return messageHeader;
    }

    public byte[] unmarshal() throws IOException {
        return toBytes();
    }

    public byte[] toBytes() throws IOException {
        try {
            return JavaStruct.pack(this, ByteOrder.LITTLE_ENDIAN);
        } catch (StructException e) {
            throw new IOException(e);
        }
    }

    @Override
    public String toString() {
        return "    {   DTXMessageHeader : { " + "\n" +
                "       magic : " + magic + "\n" +
                "       cb : " + cb +  "\n" +
                "       FragmentIndex : " + fragmentIndex + "\n" +
                "       FragmentCount : " + fragmentCount + "\n" +
                "       MessageLength : " + length +  "\n" +
                "       Identifier : " + identifier + "\n" +
                "       conversationIndex : " + conversationIndex + "\n" +
                "       ChannelCode : " + channelCode + "\n" +
                "       ExpectsReply : " + expectsReply + "\n" +
                "   }";
    }
}

