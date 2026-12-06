package com.xiao.ios.common;

import java.util.UUID;

public class PairRecords {

    private PairRecords() { // Utility
    }

    public static String generateHostId(String hostname) {
        return UUID.nameUUIDFromBytes(hostname.getBytes()).toString();
    }
}
