package com.xiao.ios.screencapture.dict;


import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumber;
import com.xiao.ios.screencapture.coreMedia.FormatDescriptor;
import com.xiao.ios.screencapture.packet.AsyncPacket;
import com.xiao.ios.screencapture.packet.Packet;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.*;
import java.util.ArrayList;

public class TestDict {

    private String fixturesFolder;

    static private Logger logger =  LoggerFactory.getLogger(TestDict.class);

    @BeforeMethod
    public void setup() throws Exception {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator + "fixtures";

    }

    @Test
    public void TestIntDict() throws Exception {
        String intdict = fixturesFolder + File.separator + "intdict.bin";
        byte[] intdictdata = ByteArrayUtil.readBytes(intdict);

        IndexKeyDict mydict = IndexKeyDict.NewIndexDictFromBytes(intdictdata);

        Assert.assertEquals(mydict.entries.size(),2);

        Assert.assertEquals(49,mydict.entries.get(0).key);

        Assert.assertTrue(mydict.entries.get(0).value instanceof IndexKeyDict);

        var nestedDict = (IndexKeyDict)mydict.entries.get(0).value;
        Assert.assertEquals(nestedDict.entries.size(),1);
        Assert.assertEquals(105,nestedDict.entries.get(0).key);
        Assert.assertEquals(36,((byte[])nestedDict.entries.get(0).value).length);

        Assert.assertEquals(52,mydict.entries.get(1).key);
        Assert.assertEquals( "H.264",mydict.entries.get(1).value);


    }

    @Test
    public void TestBooleanEntry() throws Exception {
        String file = fixturesFolder + File.separator + "bulvalue.bin";
        byte[] dat = ByteArrayUtil.readBytes(file);
        StringKeyDict stringKeyDict = StringKeyDict.NewStringDictFromBytes(dat);

        Assert.assertEquals(stringKeyDict.entries.size(),1);
        Assert.assertEquals(stringKeyDict.entries.get(0).key,"Valeria");
        Assert.assertEquals((boolean)(stringKeyDict.entries.get(0).value),true);



    }

    @Test
    public void TestSimpleDict() throws Exception {
        String file = fixturesFolder + File.separator + "dict.bin";

        byte[] dat = ByteArrayUtil.readBytes(file);
        StringKeyDict mydict = StringKeyDict.NewStringDictFromBytes(dat);

        Assert.assertEquals(mydict.entries.size(),3);
        Assert.assertEquals(mydict.entries.get(0).key,"Valeria");
        Assert.assertEquals((boolean)(mydict.entries.get(0).value),true);


        Assert.assertEquals(mydict.entries.get(1).key,"HEVCDecoderSupports444");
        Assert.assertEquals((boolean)(mydict.entries.get(1).value),true);

        Assert.assertEquals(mydict.entries.get(2).key,"DisplaySize");

        var displaySize = (StringKeyDict) mydict.entries.get(2).value;
        Assert.assertEquals(displaySize.entries.size(),2);

        Assert.assertEquals(displaySize.entries.get(0).key,"Width");
        var number = (NSNumber)(displaySize.entries.get(0).value);
        Assert.assertEquals(number.getDoubleValue(),1920d);

        number = (NSNumber)(displaySize.entries.get(1).value);
        Assert.assertEquals(displaySize.entries.get(1).key,"Height");
        Assert.assertEquals(number.getDoubleValue(),1200d);
    }


    @Test
    public void TestComplexDict() throws Exception {
        String file = fixturesFolder + File.separator + "complex_dict.bin";
        byte[] dat = ByteArrayUtil.readBytes(file);
        StringKeyDict mydict = StringKeyDict.NewStringDictFromBytes(dat);

        var a = mydict.entries.get(2).value;
        Assert.assertEquals(mydict.entries.size(),3);
        logger.info("{}",a);

        Assert.assertTrue(a instanceof FormatDescriptor);



    }


    @Test
    public void TestStringFunction() throws Exception {
        //TODO: add an assertion

        StringKeyDict dict1 = AsyncPacket.CreateHpa1DeviceInfoDict();
        logger.info(dict1.toString());

        IndexKeyEntry indexKeyEntry = new IndexKeyEntry();

        var  list = new ArrayList<IndexKeyEntry>();
        list.add(indexKeyEntry);

        logger.info(Packet.createHpa1DeviceInfoDict().toString());

        FormatDescriptor formatDescriptor = new FormatDescriptor(Constance.MEDIA_TYPE_VIDEO,500,
                500,Constance.CODEC_AVC_1,new IndexKeyDict(),null,null);

        indexKeyEntry.key = (short) 5;
        indexKeyEntry.value = formatDescriptor;

        IndexKeyDict numberDict = new IndexKeyDict();
        numberDict.entries = list;

        logger.info(numberDict.toString());

    }



}
