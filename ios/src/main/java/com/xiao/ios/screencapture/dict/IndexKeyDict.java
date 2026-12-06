package com.xiao.ios.screencapture.dict;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.common.Parserutil;
import com.xiao.ios.util.ByteArrayUtil;
import org.apache.commons.lang3.ArrayUtils;
import org.javatuples.Pair;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


public class IndexKeyDict {
    public List<IndexKeyEntry> entries = new ArrayList<>();

    public Object getValue(short index) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).key == index) {
                return entries.get(i).value;
            }
        }
        return null;
    }

//    public  IndexKeyDict(List<IndexKeyEntry> entries) {
//        super();
//        this.entries = entries;
//    }


    public static IndexKeyDict NewIndexDictFromBytes(byte[] data) throws NSNumberException, QuickTimeException, IOException {
        return NewIndexDictFromBytesWithCustomMarker(data, Constance.DICTIONARY_MAGIC);
    }

    public static IndexKeyDict NewIndexDictFromBytesWithCustomMarker(byte[] data, int magic) throws NSNumberException, QuickTimeException, IOException {
        Pair<Integer, byte[]> pair = Parserutil.ParseLengthAndMagic(data, magic);
        byte[] remainingBytes = pair.getValue1();

        IndexKeyDict dict = new IndexKeyDict();

        byte[] slice = remainingBytes;
        while (slice.length > 0 ){
            Pair<Integer,byte[]> pair1 = Parserutil.ParseLengthAndMagic(slice,Constance.KEY_VALUE_PAIR_MAGIC);
            int keyValuePairLength = pair1.getValue0();
            byte[] keyValuePair = ArrayUtils.subarray(slice,8,keyValuePairLength);
            IndexKeyEntry intDictEntry = IndexKeyEntry.parseIntDictEntry(keyValuePair);
            dict.entries.add(intDictEntry);
            slice = ByteArrayUtil.copyArrayToEnd(slice,keyValuePairLength );
        }

        return dict;
    }

    @Override
    public String toString() {
        return "IndexKeyDict {" + " \n" +
                " entries=" + entries + ", \n" +
                '}';
    }
}
