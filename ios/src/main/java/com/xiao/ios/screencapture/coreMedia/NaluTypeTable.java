package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.util.ByteArrayUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class NaluTypeTable {

    private NaluTypeTable() {}

    protected static final String[] naluTypes = {
            "unspecified", "coded slice", "data partition A",
            "data partition B", "data partition C", "IDR", "SEI", "sequence parameter set", "picture parameter set",
            "access unit delim", "end of seq", "end of stream", "filler data", "extended", "undefined"
    };

    public static String[] newTable() {
        return naluTypes;
    }

    public static String getNaluDetails(byte[] nalu) {
        if (nalu == null) {
            return "[]";
        }
        byte[] slice = nalu;

        StringBuilder sb = new StringBuilder();
        sb.append("[");

        while (slice.length > 0) {
            ByteBuffer byteBuffer = ByteBuffer.wrap(slice);
            byteBuffer.order(ByteOrder.BIG_ENDIAN);
            int length = byteBuffer.getInt();
            if (length > nalu.length) {
                length = nalu.length;
            }
            sb.append(String.format("{len:%d type:%s}", length, getType(slice[4])));
            slice = ByteArrayUtil.copyArrayToEnd(slice, length + 4);
        }

        sb.append("]");
        return sb.toString();
    }

    public static String getType(byte type) {
        int combiner = 0x1f;
        int result = combiner & type;
        return naluTypes[result];
    }
}
