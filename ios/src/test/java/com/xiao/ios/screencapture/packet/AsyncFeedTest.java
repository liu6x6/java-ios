package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class AsyncFeedTest {

    private static Logger logger = LoggerFactory.getLogger(AsyncFeedTest.class);
    private String fixturesFolder;
    @BeforeMethod
    public void setUp() {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator +  "packet" + File.separator +  "fixtures";
    }

    private byte[] loadfromName(String name) {
        String file = fixturesFolder + File.separator + name;
        byte[] dat = ByteArrayUtil.readBytes(file);
        return dat.clone();
    }


    private static String expectedString = """
    ASYN_SBUF{ClockRef:7ffb5cc32f60, sBuf:{OutputPresentationTS:CMTime{95911997690984/1000000000, flags:KCMTimeFlagsHasBeenRounded, epoch:0}, NumSamples:1, Nalus:[{len:30 type:SEI},{len:90712 type:IDR},], fdsc:fdsc:{MediaType:Video, VideoDimension:(1126x2436), Codec:AVC-1, PPS:27640033ac5680470133e69e6e04040404, SPS:28ee3cb0, Extensions:IndexKeyDict:[{49 : IndexKeyDict:[{105 : 0x01640033ffe1001127640033ac5680470133e69e6e0404040401000428ee3cb0fdf8f800},]},{52 : H.264},]}, attach:IndexKeyDict:[{28 : IndexKeyDict:[{46 : Float64[2436.000000]},{47 : Float64[2436.000000]},]},{29 : Int32[0]},{26 : IndexKeyDict:[{46 : Float64[1126.000000]},{47 : Float64[2436.000000]},{45 : Float64[0.000000]},{44 : Float64[0.000000]},]},{27 : IndexKeyDict:[{46 : Float64[1126.000000]},{47 : Float64[2436.000000]},{45 : Float64[0.000000]},{44 : Float64[0.000000]},]},], sary:IndexKeyDict:[{4 : %!s(bool=false)},], SampleTimingInfoArray:{Duration:CMTime{1/60, flags:KCMTimeFlagsHasBeenRounded, epoch:0}, PresentationTS:CMTime{95911997690984/1000000000, flags:KCMTimeFlagsHasBeenRounded, epoch:0}, DecodeTS:CMTime{0/0, flags:KCMTimeFlagsValid, epoch:0}}}}
    """;

    @Test
    public void TestFeed() throws Exception {
        byte [] dat = loadfromName("asyn-feed");
        dat = ByteArrayUtil.copyArrayToEnd(dat, 4);
        AsyncCmSampleBufPacket feedPacket = AsyncCmSampleBufPacket.NewAsynCmSampleBufPacketFromBytes(dat);

        logger.debug("{}",feedPacket);
        Assert.assertEquals(0x7ffb5cc32f60L,feedPacket.clockRef);
//        Assert.assertEquals( expectedString, feedPacket.toString());
        Assert.assertEquals( Constance.MEDIA_TYPE_VIDEO, feedPacket.cmSampleBuf.mediaType);

    }

    @Test
    public void TestEat() throws Exception {
        byte [] dat = loadfromName("asyn-eat");
//        dat = ByteArrayUtil.copyArrayToEnd(dat, 4);

        AsyncCmSampleBufPacket feedPacket = AsyncCmSampleBufPacket.NewAsynCmSampleBufPacketFromBytes(dat);
        Assert.assertEquals((0x133959728L), feedPacket.clockRef);
        Assert.assertEquals( Constance.MEDIA_TYPE_SOUND, feedPacket.cmSampleBuf.mediaType);

    }



}
