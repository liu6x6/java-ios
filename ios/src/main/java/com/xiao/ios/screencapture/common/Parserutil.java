package com.xiao.ios.screencapture.common;

import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

import org.javatuples.Pair;

public class Parserutil {
    static Logger logger = LoggerFactory.getLogger(Parserutil.class);

    static public Map<Integer,String> helperMap = new HashMap<>();
    static {
        helperMap.put(0x6964786b,"IntKey");
        helperMap.put(0x7374726b,"StringKey");
        helperMap.put(0x6B657976,"KeyValuePairMagic");
        helperMap.put(0x62756C76,"BooleanValueMagic");
        helperMap.put(0x64696374,"DictionaryMagic");
        helperMap.put(0x73747276,"StringValueMagic");
        helperMap.put(0x64617476,"DataValueMagic");
        helperMap.put(0x62756C7,"FloatValueMagic");

        helperMap.put(0x6173796E,"ASYN_PACKET_MAGIC");

        helperMap.put(0x66656564,"FEED");
        helperMap.put(0x746A6D70,"TJMP");
        helperMap.put(0x73726174,"SRAT");
        helperMap.put(0x73707270,"SPRP");
        helperMap.put(0x74626173,"TBAS");
        helperMap.put(0x72656C73,"RELS");

        helperMap.put(0x68706431,"HPD1");
        helperMap.put(0x68706131,"HPA1");
        helperMap.put(0x6E656564,"NEED");
        helperMap.put(0x65617421,"EAT");
        helperMap.put(0x68706430,"HPD0");
        helperMap.put(0x68706130,"HPA0");


    }

    public static byte[] WriteLengthAndMagic(int length, int magic) {
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(length);
        buffer.putInt(magic);

        return buffer.array();
    }

    public static Pair<Integer,byte[]> ParseLengthAndMagic(byte[] bytes, int exptectedMagic) {
        int length = ByteArrayUtil.readInt(bytes, 0);
        int magic = ByteArrayUtil.readInt(bytes, 4);


        if (length > bytes.length) {
             System.out.println("invalid length in header:" + length + " but only received:" + bytes.length + " bytes");
             return new Pair<>(0,bytes);
        }

        if (magic != exptectedMagic) {
//            String unknowMagic = new String(Arrays.copyOfRange(bytes,4,8));
//            String msg = String.format("magic %x != exptectedMagic %x",magic,exptectedMagic);
            logger.error("magic {} != exptectedMagic {}",helperMap.get(magic),helperMap.get(exptectedMagic));
            return new Pair<>(0,null);
        }

        byte[] body = ByteArrayUtil.copyArrayToEnd(bytes,8);

        return new Pair<>(length,body);
    }

}
