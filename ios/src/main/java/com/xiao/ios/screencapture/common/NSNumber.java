package com.xiao.ios.screencapture.common;

import org.apache.commons.lang.ArrayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;


public class NSNumber {

    public static final int NUMBER_VALUE_MAGIC = 0x6E6D6276;

    private byte typeSpecifier;
    private int intValue;
    private long longValue;
//    private float floatValue;
    private double doubleValue;


    public int getIntValue() {
        return intValue;
    }

    public long getLongValue() {
        return longValue;
    }

//    public float getFloatValue() {
//        return floatValue;
//    }

    public double getDoubleValue() {
        return doubleValue;
    }

    static Logger logger = LoggerFactory.getLogger("Quicktime-NSNumber");


    public NSNumber() {
    }

    public NSNumber(byte typeSpecifier, int intValue) {
        this.typeSpecifier = typeSpecifier;
        this.intValue = intValue;
    }

    public NSNumber(byte typeSpecifier, long value) {
        this.typeSpecifier = typeSpecifier;
        this.longValue = value;
    }

//    public NSNumber(byte typeSpecifier, float value) {
//        this.typeSpecifier = typeSpecifier;
//        this.floatValue = value;
//    }

    public NSNumber(byte typeSpecifier, double value) {
        this.typeSpecifier = typeSpecifier;
        this.doubleValue = value;
    }

    //NewNSNumberFromUInt32 create NSNumber of type 0x03 with a 4 byte int as value
    public static NSNumber numberFromUInt32(int intValue) {
        return new NSNumber((byte) 0x03, intValue);
    }

//    public static NSNumber numberFromUInt64(long longValue) {
//        return new NSNumber((byte) 0x04, longValue);
//    }

//    public static NSNumber numberFromUFloat64(float value) {
//        return new NSNumber((byte) 0x06, value);
//    }

    public static NSNumber numberFromDouble(double value) {
        return new NSNumber((byte) 0x06, value);
    }


    public static NSNumber NewNSNumber(byte[] data) throws NSNumberException {
        byte type = data[0];
        int length = data.length;
        ByteBuffer bb = ByteBuffer.wrap(data);

        byte[] body;
        ByteBuffer b2 = ByteBuffer.allocate(8);
        b2.order(ByteOrder.LITTLE_ENDIAN);

        switch (type) {
            case 6:
                if (length != 9) {
                    logger.error("the NSNumber, type 6 should contain 9 bytes:");
                     throw new NSNumberException("the NSNumber, type 6 should contain 9 bytes");
                }

                body = Arrays.copyOfRange(data,1,9);
                ArrayUtils.reverse(body);

                b2 = ByteBuffer.wrap(body);
//                b2.order(ByteOrder.LITTLE_ENDIAN);
//                b2.flip();
                return new NSNumber((byte) 6, b2.getDouble());
            case 5:
                if (length != 5) {
                    logger.error("the NSNumber, type 5 should contain 5 bytes:");
                    throw new NSNumberException("the NSNumber, type 6 should contain 9 bytes");
                }
                body = Arrays.copyOfRange(data,1,5);
                ArrayUtils.reverse(body);
                b2 = ByteBuffer.wrap(body);
                return new NSNumber((byte)5 , b2.getInt());
            case 4:
                if (length != 9) {
                    logger.error("the NSNumber, type 4 should contain 9 bytes:");
                    return new NSNumber();
                }
                body = Arrays.copyOfRange(data,1,9);
                ArrayUtils.reverse(body);

                b2 = ByteBuffer.wrap(body);
                return new NSNumber((byte)4, b2.getLong());

            case 3:
                if (length != 5) {
                    logger.error("the NSNumber, type {} should contain 5 bytes:",type);
                    return new NSNumber();
                }
                body = Arrays.copyOfRange(data,1,5);
                ArrayUtils.reverse(body);
                b2 = ByteBuffer.wrap(body);
                return new NSNumber((byte)3 , b2.getInt());

            default:
                logger.error("unknown NSNumber type {}", type);
                throw new NSNumberException("unknown NSNumber type = " + "type");
//                return new NSNumber();
        }
    }

    public byte[] toBytes() {
        switch (typeSpecifier) {
            case 6:
                ByteBuffer byteBuffer = ByteBuffer.allocate(9);
                byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
                byteBuffer.put(typeSpecifier);
                byteBuffer.putDouble(doubleValue);
                return byteBuffer.array();
            case 4:
                ByteBuffer byteBuffer1 = ByteBuffer.allocate(9);
                byteBuffer1.order(ByteOrder.LITTLE_ENDIAN);
                byteBuffer1.put(typeSpecifier);
                byteBuffer1.putLong(longValue);
                return byteBuffer1.array();
            case 3:
                ByteBuffer byteBuffer2 = ByteBuffer.allocate(5);
                byteBuffer2.order(ByteOrder.LITTLE_ENDIAN);
                byteBuffer2.put(typeSpecifier);
                byteBuffer2.putInt(intValue);
                return byteBuffer2.array();
            default:
                logger.error("Unknown NSNumber type:{}", typeSpecifier);
                return new byte[0];
        }
    }

    @Override
    public String toString() {
        return switch (typeSpecifier) {
            case 6 -> String.format("NSNumber Float64 [%f]", doubleValue); // in jave not flot64, use double
            case 4 -> String.format("NSNumber Int32 [%d]", intValue);
            case 3 -> String.format("NSNumber Uint64 [%d]", longValue);
            default -> "Invalid Type Specifier";
        };
    }
}
