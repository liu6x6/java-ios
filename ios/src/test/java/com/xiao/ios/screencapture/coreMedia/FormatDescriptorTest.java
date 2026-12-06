package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.*;

public class FormatDescriptorTest {

    private static String ppsHex = "27640033AC5680470133E69E6E04040404";
    private static String spsHex = "28EE3CB0";

    private String fixturesFolder;

    static private Logger logger =  LoggerFactory.getLogger(FormatDescriptorTest.class);

    @BeforeMethod
    public void setUp() {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator + "fixtures";
    }


    @Test
    public void testFormatDescriptor() throws Exception {

        String file = fixturesFolder + File.separator + "formatdescriptor.bin";
        byte[] dat = ByteArrayUtil.readBytes(file);
        FormatDescriptor formatDescriptor = FormatDescriptor.NewFormatDescriptorFromBytes(dat);

        Assert.assertEquals(formatDescriptor.MediaType, Constance.MEDIA_TYPE_VIDEO);

        Assert.assertEquals( ByteArrayUtil.hexStringToBytes(ppsHex),formatDescriptor.PPS);
        Assert.assertEquals( ByteArrayUtil.hexStringToBytes(spsHex),formatDescriptor.SPS);

    }

    @Test
    public void TestParseFormatDescriptorAudio() throws Exception {

        String file = fixturesFolder + File.separator + "formatdescriptor-audio.bin";
        byte[] dat = ByteArrayUtil.readBytes(file);
        FormatDescriptor formatDescriptor = FormatDescriptor.NewFormatDescriptorFromBytes(dat);

        Assert.assertEquals(formatDescriptor.MediaType, Constance.MEDIA_TYPE_SOUND);
        logger.debug("\n{}",formatDescriptor.toString());

    }



}
