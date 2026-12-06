package com.xiao.ios.util;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.Map;

public class CommonUtils {

    private CommonUtils() { // Utility
    }

    public static byte[] hashMapToByteArray(Map<String, ?> hashMap) throws IOException {
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
             ObjectOutputStream objectOutputStream = new ObjectOutputStream(byteArrayOutputStream)) {
            objectOutputStream.writeObject(hashMap);
            return byteArrayOutputStream.toByteArray();
        }
    }
}
