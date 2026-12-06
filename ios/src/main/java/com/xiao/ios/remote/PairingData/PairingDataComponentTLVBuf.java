package com.xiao.ios.remote.PairingData;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PairingDataComponentTLVBuf {

    private PairingDataComponentTLVBuf() { // Utility
    }

    public static byte[] build(List<Map<String, Object>> components) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        for (Map<String, Object> component : components) {
            PairingDataComponentType type = (PairingDataComponentType) component.get("type");
            byteArrayOutputStream.write(type.value);
            byteArrayOutputStream.write(((byte[]) component.get("data")).length);
            byteArrayOutputStream.writeBytes((byte[]) component.get("data"));
        }
        return byteArrayOutputStream.toByteArray();
    }

    public static Map<Object, byte[]> parse(byte[] bytes) throws IOException {
        Map<Object, byte[]> mapping = new HashMap<>();
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bytes);
        while (byteArrayInputStream.available() > 0) {
            int type = byteArrayInputStream.read();
            int length = byteArrayInputStream.read();
            byte[] data = byteArrayInputStream.readNBytes(length);
            if (mapping.get(type) == null) {
                mapping.put(type, data);
            } else {
                byte[] temp = mapping.get(type);
                ByteBuffer buffer = ByteBuffer.allocate(temp.length + data.length);
                buffer.put(temp);
                buffer.put(data);
                mapping.put(type, buffer.array());
            }
        }
        return mapping;
    }
}
