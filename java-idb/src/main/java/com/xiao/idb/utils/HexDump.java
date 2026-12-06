package com.xiao.idb.utils;

import java.io.ByteArrayOutputStream;

public class HexDump {

    public static String hexDump(byte[] data)  {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            org.apache.commons.io.HexDump.dump(data,0,out,0);
            return out.toString();
        } catch (Exception e) {
            MyLogger.logError("Could not dump data");
            return  "";
        }

    }

    public static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xFF & b);
            if (hex.length() == 1) {
                hexString.append('0'); // Pad with leading zero if necessary
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
