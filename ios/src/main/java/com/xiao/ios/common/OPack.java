package com.xiao.ios.common;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Map;

public class OPack {

    private OPack() { // utility
    }

    public static byte[] encode(Map<String, Object> map) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        DataOutputStream dataOutputStream = new DataOutputStream(byteArrayOutputStream);
        encodeDict(dataOutputStream, map);
        return byteArrayOutputStream.toByteArray();
    }

    private static void encodeDict(DataOutputStream dataOutputStream, Map<String, Object> dict) throws IOException {
        int size = dict.size();
        if (size > 0xF) {
            throw new IllegalArgumentException(size + " exceeds max size of 0xF");
        }
        byte b = (byte) (0xE0 | size);
        dataOutputStream.writeByte(b);

        for (Map.Entry<String, Object> entry : dict.entrySet()) {
            encodeString(dataOutputStream, entry.getKey());
            Object value = entry.getValue();
            if (value instanceof String stringValue) {
                encodeString(dataOutputStream, stringValue);
            } else if (value instanceof byte[] bytesValue) {
                encodeData(dataOutputStream, bytesValue);
            } else {
                throw new IllegalArgumentException("Can't encode type " + value.getClass().getSimpleName());
            }
        }
    }

    private static void encodeString(DataOutputStream dataOutputStream, String s) throws IOException {
        writeLengthBasedIdentifier(dataOutputStream, (byte) 0x40, s.length());
        dataOutputStream.writeBytes(s);
    }

    private static void encodeData(DataOutputStream dataOutputStream, byte[] b) throws IOException {
        writeLengthBasedIdentifier(dataOutputStream, (byte) 0x70, b.length);
        dataOutputStream.write(b);
    }

    private static void writeLengthBasedIdentifier(DataOutputStream dataOutputStream, byte t, int l) throws IOException {
        byte[] id = createIdentifierWithLength(t, l);
        dataOutputStream.write(id);
    }

    private static byte[] createIdentifierWithLength(byte t, int l) {
        if (l <= 0xF) {
            return new byte[]{(byte) (t | l)};
        } else if (l < 0x20) {
            byte inc = (byte) (Byte.toUnsignedInt(t) + (1 << 4));
            return new byte[]{(byte) (inc | (l & 0xF))};
        } else if (l <= 0xFF) {
            byte inc = (byte) ((Byte.toUnsignedInt(t) + (2 << 4)) | 0x1);
            return new byte[]{inc, (byte) l};
        } else {
            throw new IllegalArgumentException("String too long: " + l);
        }
    }
}
