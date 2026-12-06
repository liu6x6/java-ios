package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class AudioStreamBasicDescriptionTest {

    private String fixturesFolder;

    static private Logger logger =  LoggerFactory.getLogger(AudioStreamBasicDescriptionTest.class);

    @BeforeMethod
    public void setUp() {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator + "fixtures";
    }


    @Test
    public void testAudioStreamBasicDescription() throws Exception {
        String file = fixturesFolder + File.separator + "adsb-from-hpa-dict.bin";
        byte[] dat = ByteArrayUtil.readBytes(file);

        var adsb = new AudioStreamBasicDescription(12,4,1,4,2,16,0,48000,0);
        byte[] description = adsb.SerializeAudioStreamBasicDescription();

        Assert.assertEquals(description.length, dat.length);
        Assert.assertEquals(description,dat);

        var parsedAdsb = AudioStreamBasicDescription.NewAudioStreamBasicDescriptionFromBytes(dat);
        Assert.assertNotNull(parsedAdsb);

    }
}
