package com.xiao.ios.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class HexDump {

    private HexDump() { // Utility
    }

    public static String hexDump2(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        org.apache.commons.io.HexDump.dump(data,0,out,0);
        return out.toString();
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
