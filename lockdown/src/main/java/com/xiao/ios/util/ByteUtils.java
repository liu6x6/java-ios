package com.xiao.ios.util;

import org.apache.commons.io.HexDump;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

//import java.nio.ByteBuffer;
//import java.nio.ByteOrder;

public class ByteUtils {

    private ByteUtils() {
        // Utility
    }

    public static long swap16(long value) {
        return (((value & 0x0000FF00) >> 8) |
                ((value & 0x000000FF) << 8) );
    }

    public static long swap32(long value) {
        return (((value & 0xFF000000L) >> 24) |
                ((value & 0x00FF0000) >> 8) |
                ((value & 0x0000FF00) << 8) |
                ((value & 0x000000FF) << 24) );
    }

    public static int readInt32BE(byte[] b, int pos) {
        return (((b[pos] & 0xFF) << 24) |
                ((b[pos+1] & 0xFF) << 16) |
                ((b[pos+2] & 0xFF) << 8) | (b[pos+3] & 0xFF));
    }

    public static void writeInt32BE(byte[] b, int pos, int val) {
        b[pos+0] = (byte) ((val & 0xFF000000) >> 24);
        b[pos+1] = (byte) ((val & 0x00FF0000) >> 16);
        b[pos+2] = (byte) ((val & 0x0000FF00) >> 8);
        b[pos+3] = (byte) (val & 0x000000FF);
    }

    public static int readInt32LE(byte[] b, int pos) {
        return (((b[pos+3] & 0xFF) << 24) |
                ((b[pos+2] & 0xFF) << 16) |
                ((b[pos+1] & 0xFF) << 8) | (b[pos] & 0xFF) );
    }

    public static void writeInt32LE(byte[] b, int pos, int val) {
        b[pos+3] = (byte) ((val & 0xFF000000) >> 24);
        b[pos+2] = (byte) ((val & 0x00FF0000) >> 16);
        b[pos+1] = (byte) ((val & 0x0000FF00) >> 8);
        b[pos] = (byte) (val & 0x000000FF);
    }

    public static void writeInt16LE(byte[] b, int pos, int val) {
        b[pos+1] = (byte) ((val & 0x0000FF00) >> 8);
        b[pos] = (byte) (val & 0x000000FF);
    }

    public static int readInt16LE(byte[] b, int pos) {
        return (((b[pos+1] & 0xFF) << 8) | (b[pos] & 0xFF));
    }

    public static int int32BE(InputStream is) throws IOException {
        byte[] res = new byte[4];
        if (is.read(res) == 4) {
            return readInt32BE(res, 0);
        }
        return 0;
    }

    public static byte[] int32BE(int val) {
        byte[] res = new byte[4];
        writeInt32BE(res, 0, val);
        return res;
    }

    public static byte[] int64LE(int val) {
        byte[] res = new byte[8];
        writeInt32LE(res, 0, val);
        writeInt32LE(res, 4, 0);
        return res;
    }

    public static int int64LE(InputStream is) throws IOException {
        int res = int32LE(is);
        int32LE(is);
        return res;
    }

    public static int int32LE(InputStream is) throws IOException {
        byte[] res = new byte[4];
        if (is.read(res) == 4) {
            return readInt32LE(res, 0);
        }
        return 0;
    }

    public static byte[] int32LE(int val) {
        byte[] res = new byte[4];
        writeInt32LE(res, 0, val);
        return res;
    }

    public static int int16LE(InputStream is) throws IOException {
        byte[] res = new byte[2];
        if (is.read(res) == 2) {
            return readInt16LE(res, 0);
        }
        return 0;
    }

    public static byte[] int16LE(int val) {
        byte[] res = new byte[2];
        writeInt16LE(res, 0, val);
        return res;
    }

    public static byte[] concat(byte[]...bs) throws IOException {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        for(byte[] b : bs) {
            os.write(b);
        }
        return os.toByteArray();
    }

    public static byte[] concat(List<byte[]> list) throws IOException {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        for(byte[] b : list) {
            os.write(b);
        }
        return os.toByteArray();
    }

    public static byte[] zero(int size) {
        return new byte[size];
    }

    public static String toHexStringShort(byte[] bytes) {
        return toHexString(bytes, 100);
    }

    public static String toHexString(byte[] bytes) {
        return toHexString(bytes, null);
    }

    public static String toHexString(byte[] bytes, Integer max) {
        StringBuilder buffer = new StringBuilder();
        int count = 0;
        for(byte b : bytes) {
            buffer.append(String.format("%02X", b&0xFF));
            if(max!=null && count++>max) {
                buffer.append("...");
                break;
            }
            else {
                buffer.append(" ");
            }
        }
        return buffer.toString();
    }

    public static String toHexString2(byte[] bytes) {
        StringBuilder buffer = new StringBuilder();
        int count = 0;
        for(byte b : bytes) {
            buffer.append(String.format("%02X", b&0xFF));
        }
        return buffer.toString();
    }

    public static String getHexString(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        HexDump.dump(data,0,out,0);
        return out.toString();
    }
    public static void hexDump(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        HexDump.dump(data,0,out,0);
    }


    public static byte[] reduce(byte[] b, int start, int end) {
        int length = end-start;
        byte[] res = new byte[length];
        for(int i=0; i<length; i++) {
            res[i] = b[start+i];
        }
        return res;
    }

    public static byte[] subBytes(byte[] src, int begin, int count) {
        byte[] bs = new byte[count];
        System.arraycopy(src, begin, bs, 0, count);
        return bs;
    }

    public static byte[] longToBytes(long x) {
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(x);
        return buffer.array();
    }
}