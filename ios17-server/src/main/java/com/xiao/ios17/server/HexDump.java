package com.xiao.ios17.server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class HexDump {

    private HexDump() { // Utility
    }

    public static String hexDump(byte[] data) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        org.apache.commons.io.HexDump.dump(data, 0, out, 0);
        return out.toString();
    }
}
