package com.xiao.ios.screencapture.dict;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.common.Parserutil;
import com.xiao.ios.util.ByteArrayUtil;
import org.apache.commons.lang3.ArrayUtils;
import org.javatuples.Pair;

import java.io.IOException;
import java.util.Arrays;

public class StringKeyEntry {
    public String key;
    public Object value;

    public StringKeyEntry(String key,Object value) {
        this.key = key;
        this.value = value;
    }

    //ParseKeyValueEntry parses a byte array into a StringKeyEntry assuming the array starts with a 4 byte length followed by the "keyv" magic
    public static StringKeyEntry parseKeyValueEntry(byte[] data) throws NSNumberException, QuickTimeException, IOException {
        Pair<Integer,byte[]> pair=  Parserutil.ParseLengthAndMagic(data, Constance.KEY_VALUE_PAIR_MAGIC);
        int keyValuePairLength = pair.getValue0();
        byte[] keyValuePairData = Arrays.copyOfRange(data,8,keyValuePairLength);
        return parseEntry(keyValuePairData);
    }

    public static StringKeyEntry parseEntry(byte[] bytes) throws NSNumberException, QuickTimeException, IOException {
        Pair<String,byte[]> pair = parseKey(bytes);
        String key = pair.getValue0();

        // TBD: - if key is empty
        byte[] remainingBytes = pair.getValue1();
        Object value = StringKeyDict.parseValue(remainingBytes);
        return new StringKeyEntry(key,value);
    }

    public static  Pair<String,byte[]> parseKey(byte[] bytes) {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(bytes, Constance.STRING_KEY);
        int keyLength = pair.getValue0();
        byte[] data = ArrayUtils.subarray(bytes,8,keyLength);
        String key = new  String(data);
        byte[] res = ByteArrayUtil.copyArrayToEnd(bytes,keyLength);

        return new Pair<>(key,res);
    }

    @Override
    public String toString() {
        return "StringKeyEntry {" + " \n" +
                "key='" + key + ", \n" +
                " value=" + value + ", \n" +
                '}';
    }
}
