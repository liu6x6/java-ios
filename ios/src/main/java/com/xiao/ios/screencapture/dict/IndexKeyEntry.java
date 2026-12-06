package com.xiao.ios.screencapture.dict;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.common.Parserutil;
import org.apache.commons.lang3.ArrayUtils;
import org.javatuples.Pair;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class IndexKeyEntry {
    public short key;
    public Object value;

    public static IndexKeyEntry parseIntDictEntry(byte[] bytes) throws NSNumberException, QuickTimeException, IOException {
        Pair<Short,byte[]> pair = parseIntKey(bytes);
        short key = pair.getValue0();
        byte[] remainingBytes = pair.getValue1();

        Object value = StringKeyDict.parseValue(remainingBytes);
        IndexKeyEntry entry =  new IndexKeyEntry();
        entry.key = key;
        entry.value = value;
        return entry;
    }

    public static Pair<Short, byte[]> parseIntKey(byte[] bytes) {
        Pair<Integer, byte[]> pair = Parserutil.ParseLengthAndMagic(bytes, Constance.INT_KEY);
        int keyLength = pair.getValue0();

        byte[] body = ArrayUtils.subarray(bytes, 8, bytes.length );
        ByteBuffer byteBuffer = ByteBuffer.wrap(body);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        short key = byteBuffer.getShort();
        byte[] rest = ArrayUtils.subarray(bytes, keyLength, bytes.length );
        return new Pair<>(key, rest);

    }

    @Override
    public String toString() {
        return "IndexKeyEntry {" + " \n" +
                "key=" + key +  ", \n" +
                " value=" + value + ", \n" +
                '}';
    }
}
