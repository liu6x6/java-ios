package com.xiao.ios.util;

import org.apache.commons.lang3.ArrayUtils;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

public class ByteArrayUtil {

    static private Logger logger =  LoggerFactory.getLogger(ByteArrayUtil.class);


    private ByteArrayUtil() { // Utility
    }

    public static int readFirstInt(byte[] bytes) {
        byte[] body = ArrayUtils.subarray(bytes, 0, 4);
        ByteBuffer byteBuffer = ByteBuffer.wrap(body);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        return byteBuffer.getInt();
    }

    public static int readInt(byte[] bytes, int startIndex) {
        byte[] body = ArrayUtils.subarray(bytes, startIndex, startIndex + 4);
        ByteBuffer byteBuffer = ByteBuffer.wrap(body);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        return byteBuffer.getInt();
    }

    public static long readFirstLong(byte[] bytes) {
        byte[] body = ArrayUtils.subarray(bytes, 0,  8);
        ByteBuffer byteBuffer = ByteBuffer.wrap(body);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        return byteBuffer.getLong();
    }

    public static long readLong(byte[] bytes, int startIndex) {
        byte[] body = ArrayUtils.subarray(bytes, startIndex, startIndex + 8);
        ByteBuffer byteBuffer = ByteBuffer.wrap(body);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        return byteBuffer.getLong();
    }


    // 0 -> startIndex
    public static byte[] subArrayFromStart(byte[] bytes, int length) {
        return ArrayUtils.subarray(bytes, 0, length);
    }

    // start --> end
    public static byte[] subArrayToEnd(byte[] bytes, int startIndex) {
        return ArrayUtils.subarray(bytes, startIndex, bytes.length);
    }
    // faster byte array

    // start --> end
    public static byte[] copyArrayToEnd(byte[] bytes, int startIndex) {
        return Arrays.copyOfRange(bytes, startIndex, bytes.length);
    }

    public static byte[] copyArrayFromStart(byte[] bytes, int length) {
        return Arrays.copyOfRange(bytes, 0, length);
    }

    public static byte[] readArray(byte[] bytes, int start,int length) {
        return Arrays.copyOfRange(bytes, start, start + length);
    }

    public static byte[] getIntBytes(int v) {
        ByteBuffer byteBuffer = ByteBuffer.allocate(4);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt(v);
        return  byteBuffer.array();
    }

    // for test UTILS
    public static byte[] readBytes(String fileName) {

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(fileName))) {
            int size = 1024;
            byte[] buffer = new byte[size];
            int length;
            while ((length = bufferedInputStream.read(buffer, 0 , size)) != -1) {
                byteArrayOutputStream.write(buffer, 0, length);
            }
        } catch (IOException e) {
            logger.error("Failed to read the info.plist from {}",fileName);
        }
        return byteArrayOutputStream.toByteArray();
    }

    public static byte[] hexStringToBytes(String hexString) {
        int len = hexString.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hexString.charAt(i), 16) << 4)
                    + Character.digit(hexString.charAt(i + 1), 16));
        }
        return data;
    }

}
