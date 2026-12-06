package com.xiao.ios.screencapture.dict;

import com.xiao.ios.screencapture.common.NSNumber;
import com.xiao.ios.screencapture.packet.AsyncPacket;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class TestDictSerialize {


    private String fixturesFolder;

    static private Logger logger =  LoggerFactory.getLogger(TestDictSerialize.class);

    @BeforeMethod
    public void setup() throws Exception {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator + "fixtures";

    }

    @Test
    public void TestBooleanSerialization() throws IOException {
        String file = fixturesFolder + File.separator + "bulvalue.bin";
        byte[] dat = ByteArrayUtil.readBytes(file);

        StringKeyDict stringKeyDict  = new StringKeyDict();
        StringKeyEntry stringKeyEntry = new StringKeyEntry("Valeria",true);
        stringKeyDict.entries.add(stringKeyEntry);


        byte[] serializedDict = StringKeyDict.SerializeStringKeyDict(stringKeyDict);

        logger.info("serializedDict = \n{}", HexDump.hexDump2(serializedDict));

        logger.info("dat = \n{}", HexDump.hexDump2(dat));

        Assert.assertEquals(dat, serializedDict);

    }

    @Test
    public void TestFullSerialization() throws IOException {
        String file = fixturesFolder + File.separator + "serialize_dict.bin";
        byte[] dictBytes = ByteArrayUtil.readBytes(file);

        String file1 = fixturesFolder + File.separator + "dict.bin";
        byte[] dictBytes2 = ByteArrayUtil.readBytes(file1);

        StringKeyDict dict = AsyncPacket.CreateHpa1DeviceInfoDict();
        byte[] serializedBytes = StringKeyDict.SerializeStringKeyDict(dict);

        logger.info("serializedDict = \n{}", HexDump.hexDump2(serializedBytes));
        logger.info("dictBytes = \n{}", HexDump.hexDump2(dictBytes));
        Assert.assertEquals( dictBytes, serializedBytes);


        StringKeyDict dict1 = AsyncPacket.CreateHpd1DeviceInfoDict();
        byte[] serializedBytes2 = StringKeyDict.SerializeStringKeyDict(dict1);
        logger.info("serializedBytes2 = \n{}", HexDump.hexDump2(serializedBytes2));
        logger.info("dictBytes2 = \n{}", HexDump.hexDump2(dictBytes2));
        Assert.assertEquals(dictBytes2, serializedBytes2);

    }

    @Test
    public void TestNumber_() throws IOException {

        ByteBuffer byteBuffer = ByteBuffer.allocate(8);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putDouble(1920d);
        var a = byteBuffer.array();

        ByteBuffer byteBuffer1 = ByteBuffer.allocate(8);
        byteBuffer1.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer1.putDouble(1200);
        var b = byteBuffer1.array();

        logger.info("a = \n{}", HexDump.hexDump2(a));
        logger.info("b = \n{}", HexDump.hexDump2(b));

        NSNumber nsNumber = NSNumber.numberFromDouble(1920d);
        NSNumber nsNumber1 = NSNumber.numberFromDouble(1200);

        logger.info("1920 number = \n{}", HexDump.hexDump2(nsNumber.toBytes()));
        logger.info("1200 number = \n{}", HexDump.hexDump2(nsNumber1.toBytes()));


    }

}
