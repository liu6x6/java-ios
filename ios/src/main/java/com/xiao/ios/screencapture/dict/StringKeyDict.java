package com.xiao.ios.screencapture.dict;


import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumber;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.common.Parserutil;
import com.xiao.ios.screencapture.coreMedia.FormatDescriptor;
import com.xiao.ios.util.ByteArrayUtil;
import org.apache.commons.lang3.ArrayUtils;
import org.javatuples.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;

public class StringKeyDict {

    static Logger logger = LoggerFactory.getLogger("Quicktime-StringKeyDict");

    public ArrayList<StringKeyEntry> entries = new ArrayList<>();

    public StringKeyDict() {
//        entries = new LinkedList<>();
    }

    public StringKeyDict(byte[] bytes) throws NSNumberException, QuickTimeException, IOException {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(bytes, Constance.DICTIONARY_MAGIC);
        byte[] remainingBytes = pair.getValue1();
        byte[] slice = remainingBytes;
        while (slice.length > 0) {
            Pair<Integer,byte[]> pair1 = Parserutil.ParseLengthAndMagic(slice,Constance.KEY_VALUE_PAIR_MAGIC);
            int keyValuePairLength = pair1.getValue0();

            byte[] keyValuePairData = ArrayUtils.subarray(slice,8,keyValuePairLength);
            StringKeyEntry parseDictEntry = StringKeyEntry.parseEntry(keyValuePairData);
            entries.add(parseDictEntry);
            slice = ByteArrayUtil.copyArrayToEnd(slice,keyValuePairLength);
        }

    }

    public static StringKeyDict NewStringDictFromBytes(byte[] data) throws NSNumberException, QuickTimeException, IOException {
        return new StringKeyDict(data);
    }


    public static Object parseValue(byte[] bytes) throws NSNumberException, QuickTimeException, IOException {
        int valueLength = ByteArrayUtil.readFirstInt(bytes);
        if (bytes.length < valueLength) {
            System.out.println("invalid value data length, cannot parse ");

        }
        int magic = ByteArrayUtil.readInt(bytes, 4);

        switch (magic) {
            case Constance.STRING_VALUE_MAGIC:
                byte[] s = ArrayUtils.subarray(bytes, 8, 8 + valueLength);
                return new String(s);
            case Constance.DATA_VALUE_MAGIC:
                return ArrayUtils.subarray(bytes, 8, valueLength);
            case Constance.BOOLEAN_VALUE_MAGIC:
                return bytes[8] == 1;
            case NSNumber.NUMBER_VALUE_MAGIC:
                byte[] subarray = ArrayUtils.subarray(bytes, 8, bytes.length);
                return NSNumber.NewNSNumber(subarray);
            case Constance.DICTIONARY_MAGIC:
                StringKeyDict dict = StringKeyDict.NewStringDictFromBytes(bytes);
                // if we could not get the string
                if (dict.entries.get(0).key.toString().length() == 0 ) {
                    return IndexKeyDict.NewIndexDictFromBytes(bytes);
                }
                return dict;
            case Constance.FORMAT_DESCRIPTOR_MAGIC:
                return FormatDescriptor.NewFormatDescriptorFromBytes(bytes);
            default:
                byte[] res = ArrayUtils.subarray(bytes, 4, 8);
                String msg = new String(res);
//          better throw exception
                return msg;

        }

    }


    public static byte[] SerializeStringKeyDict(StringKeyDict stringKeyDict) {
        byte[] buffer = new byte[1024 * 1024];
        int index = 0;
        byte[] slice = ByteArrayUtil.copyArrayToEnd(buffer, 8);

        for (int i = 0; i < stringKeyDict.entries.size(); ++i) {
            StringKeyEntry entry = stringKeyDict.entries.get(i);
            byte[] keyValuePair = ByteArrayUtil.copyArrayToEnd(slice, index + 8);
            int keyLength = serializeKey(entry.key, keyValuePair);
            byte[] keyValuePair2 = ByteArrayUtil.copyArrayToEnd(keyValuePair, keyLength);

            int valueLength = serializeValue(entry.value, keyValuePair2);
            byte[] res = Parserutil.WriteLengthAndMagic(keyLength + valueLength + 8, Constance.KEY_VALUE_PAIR_MAGIC);
            System.arraycopy(res, 0, slice,index,res.length);
            // need copy key   keyValuePair
            System.arraycopy(keyValuePair,0,slice,index + 8,keyLength);
            // need copy value
            System.arraycopy(keyValuePair2,0,slice,index + 8 + keyLength,keyValuePair2.length);
            index = index + keyLength + valueLength + 8;;

        }

        int dictSizePlusHeaderAndLength = index + 4 + 4;
        byte[] magicHeader = Parserutil.WriteLengthAndMagic(dictSizePlusHeaderAndLength, Constance.DICTIONARY_MAGIC);

        System.arraycopy(magicHeader,0,buffer,0,magicHeader.length);
        System.arraycopy(slice,0,buffer,8,index);
        byte[] result = ByteArrayUtil.copyArrayFromStart(buffer,dictSizePlusHeaderAndLength);
        return result;
    }

    public static int serializeKey(String string, byte[] data) {
        int keyLength = string.length() + 8;
        byte[] header = Parserutil.WriteLengthAndMagic(keyLength, Constance.STRING_KEY);
        System.arraycopy(header, 0, data, 0, 8);

        byte[] strByte = string.getBytes();
        System.arraycopy(strByte, 0, data, 8, strByte.length);

        return keyLength;
    }

    public static int serializeValue(Object obj, byte[] data) {

        byte[] header;
        if (obj instanceof Boolean) {
            header = Parserutil.WriteLengthAndMagic(9, Constance.BOOLEAN_VALUE_MAGIC);
            System.arraycopy(header, 0, data, 0, 8);

            int boolValue = 0;
            if ((boolean) obj) {
                boolValue = 1;
            }
            //
            byte[] a = ByteArrayUtil.getIntBytes(boolValue);
            System.arraycopy(a, 0, data, 8, 4);
            return 9;
        } else if (obj instanceof NSNumber) {
            NSNumber number = (NSNumber) obj;
            byte[] numberBytes = number.toBytes();
            int length = numberBytes.length + 8;
            header = Parserutil.WriteLengthAndMagic(length, NSNumber.NUMBER_VALUE_MAGIC);
            System.arraycopy(header, 0, data, 0, 8);
            System.arraycopy(numberBytes, 0, data, 8, numberBytes.length);

            return length;

        } else if (obj instanceof String) {
            byte[] stringValue = ((String) obj).getBytes();

            int length = stringValue.length + 8;
            header = Parserutil.WriteLengthAndMagic(length, Constance.STRING_VALUE_MAGIC);
            System.arraycopy(header, 0, data, 0, 8);
            System.arraycopy(stringValue, 0, data, 8, stringValue.length);

            return length;
        } else if (obj instanceof byte[]) {
            byte[] byteValue = (byte[]) obj;
            int length = byteValue.length + 8;
            header = Parserutil.WriteLengthAndMagic(length, Constance.DATA_VALUE_MAGIC);
            System.arraycopy(header, 0, data, 0, 8);
            System.arraycopy(byteValue, 0, data, 8, byteValue.length);
            return length;
        } else if (obj instanceof StringKeyDict) {
            StringKeyDict dict = (StringKeyDict) obj;
            byte[] dictValue = SerializeStringKeyDict(dict);
            System.arraycopy(dictValue, 0, data, 0, dictValue.length);
            return dictValue.length;

        } else {
            logger.error("Wrong type while serializing dict {}", obj);
        }

        return 0;
    }

    @Override
    public String toString() {
        return "StringKeyDict {" + " \n" +
                "entries=" + entries + ", \n" +
                '}';
    }
}

