package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class CMSampleBufferTest {

    private String fixturesFolder;

    static private Logger logger =  LoggerFactory.getLogger(CMSampleBufferTest.class);

    @BeforeMethod
    public void setUp() {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator +  "packet" + File.separator +  "fixtures";
    }

    @Test
    public void test_feedNoSdat() throws Exception {
        String file = fixturesFolder + File.separator + "asyn-feed-ttas-only";
        byte[] dat = ByteArrayUtil.readBytes(file);
        byte[] data = ByteArrayUtil.subArrayToEnd(dat,20);
        CMSampleBuffer sampleBuffer = CMSampleBuffer.NewCMSampleBufferFromBytesVideo(data);

        Assert.assertFalse(sampleBuffer.hasFormatDescription);

        logger.info(sampleBuffer.toString());

    }

    @Test(expectedExceptions = CMSampleBufferException.class)
    public void TestUnknownMagic() throws Exception {
        String file = fixturesFolder + File.separator + "asyn-feed-ttas-only";
        byte[] dat = ByteArrayUtil.readBytes(file);
        logger.error("origin data \n{}", HexDump.hexDump2(dat));
        // write 0x75756c6c (lluu) to 32 -- 36
        dat[32] = (byte)0x75;
        dat[33] = (byte)0x75;
        dat[34] = (byte)0x6c;
        dat[35] = (byte)0x6c;
        logger.error("after data \n{}", HexDump.hexDump2(dat));

        byte[] data = ByteArrayUtil.subArrayToEnd(dat,20);
        // should arise some exception
        CMSampleBuffer sampleBuffer = CMSampleBuffer.NewCMSampleBufferFromBytesVideo(data);

    }

    @Test
    public void TestCMSampleBuffer() throws Exception {
        String file = fixturesFolder + File.separator + "asyn-feed";
        byte[] dat = ByteArrayUtil.readBytes(file);
        byte[] data = ByteArrayUtil.subArrayToEnd(dat,20);
        CMSampleBuffer sbufPacket = CMSampleBuffer.NewCMSampleBufferFromBytesVideo(data);

        Assert.assertTrue(sbufPacket.hasFormatDescription);
        logger.info(sbufPacket.toString());

        Assert.assertEquals(Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED,sbufPacket.outputPresentationTimestamp.CMTimeFlags);

        Assert.assertEquals(0x176a7,sbufPacket.outputPresentationTimestamp.Seconds()); //TBD
        Assert.assertEquals(1,sbufPacket.sampleTimingInfoArray.length);

        CMSampleTimingInfo sampleTimingInfo = sbufPacket.sampleTimingInfoArray[0];
        Assert.assertEquals(0,sampleTimingInfo.getDuration().Seconds());
        Assert.assertEquals(0x176a7,sampleTimingInfo.getPresentationTimeStamp().Seconds());

        Assert.assertEquals(0,sampleTimingInfo.getDecodeTimeStamp().Seconds());
        Assert.assertEquals(90750,sbufPacket.sampleData.length);
        Assert.assertEquals(1,sbufPacket.numSamples);
        Assert.assertEquals(1,sbufPacket.sampleSizes.length);

        Assert.assertEquals(90750,sbufPacket.sampleSizes[0]);

        Assert.assertEquals(4,sbufPacket.attachments.entries.size());
        Assert.assertEquals(1,sbufPacket.sary.entries.size());


    }

    @Test
    public void TestCMSampleBufferNoFdsc() throws Exception {
        String file = fixturesFolder + File.separator + "asyn-feed-nofdsc";
        byte[] dat = ByteArrayUtil.readBytes(file);
        byte[] data = ByteArrayUtil.subArrayToEnd(dat,16);
        CMSampleBuffer sbufPacket = CMSampleBuffer.NewCMSampleBufferFromBytesVideo(data);
        logger.info(sbufPacket.toString());

        Assert.assertFalse(sbufPacket.hasFormatDescription);
        Assert.assertEquals(Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED,sbufPacket.outputPresentationTimestamp.CMTimeFlags);

        Assert.assertEquals(0x44b82fa09L,sbufPacket.outputPresentationTimestamp.Seconds()); //TBD
        Assert.assertEquals(1,sbufPacket.sampleTimingInfoArray.length);

        CMSampleTimingInfo sampleTimingInfo = sbufPacket.sampleTimingInfoArray[0];
        Assert.assertEquals(0,sampleTimingInfo.getDuration().Seconds());
        Assert.assertEquals(0x44b82fa09L,sampleTimingInfo.getPresentationTimeStamp().Seconds());

        Assert.assertEquals(0,sampleTimingInfo.getDecodeTimeStamp().Seconds());
        Assert.assertEquals(56604,sbufPacket.sampleData.length);
        Assert.assertEquals(1,sbufPacket.numSamples);
        Assert.assertEquals(1,sbufPacket.sampleSizes.length);

        Assert.assertEquals(56604,sbufPacket.sampleSizes[0]);

        Assert.assertEquals(4,sbufPacket.attachments.entries.size());
        Assert.assertEquals(2,sbufPacket.sary.entries.size());

    }


    @Test
    public void TestCMSampleBufferAudio() throws Exception {
        String file = fixturesFolder + File.separator + "asyn-eat";
        byte[] dat = ByteArrayUtil.readBytes(file);
        byte[] data = ByteArrayUtil.subArrayToEnd(dat, 16);
        CMSampleBuffer sbufPacket = CMSampleBuffer.NewCMSampleBufferFromBytesAudio(data);
        Assert.assertTrue(sbufPacket.hasFormatDescription);
        Assert.assertEquals(1024,sbufPacket.numSamples);
        Assert.assertEquals(1,sbufPacket.sampleSizes.length);
        Assert.assertEquals(4,sbufPacket.sampleSizes[0]);
        Assert.assertEquals(sbufPacket.numSamples * sbufPacket.sampleSizes[0],sbufPacket.sampleData.length);
        var des = sbufPacket.toString();
        logger.info("{}",sbufPacket.toString());

    }


    @Test
    public void TestCMSampleBufferAudioNoFdsc() throws Exception {
        String file = fixturesFolder + File.separator + "asyn-eat-nofdsc";
        byte[] dat = ByteArrayUtil.readBytes(file);
        byte[] data = ByteArrayUtil.subArrayToEnd(dat, 16);
        CMSampleBuffer sbufPacket = CMSampleBuffer.NewCMSampleBufferFromBytesAudio(data);
        logger.info(sbufPacket.toString());

        Assert.assertFalse(sbufPacket.hasFormatDescription);
        Assert.assertEquals(1024,sbufPacket.numSamples);
        Assert.assertEquals(1,sbufPacket.sampleSizes.length);
        Assert.assertEquals(4,sbufPacket.sampleSizes[0]);
        Assert.assertEquals(sbufPacket.numSamples * sbufPacket.sampleSizes[0],sbufPacket.sampleData.length);
        var des = sbufPacket.toString();
        logger.info("{}",sbufPacket.toString());
    }


}
