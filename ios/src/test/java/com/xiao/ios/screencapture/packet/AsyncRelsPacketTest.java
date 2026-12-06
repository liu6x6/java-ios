package com.xiao.ios.screencapture.packet;

import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class AsyncRelsPacketTest {

    private static Logger logger = LoggerFactory.getLogger(AsyncRelsPacketTest.class);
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

    @Test
    public void testLoadPacket() throws Exception {
        byte[] data = loadfromName("asyn-rels");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);
        AsyncRelsPacket relsPacket = AsyncRelsPacket.newAsyncRelsPacketFromBytes(data);
         Assert.assertEquals(0x7fba35608a00L, relsPacket.clockRef);
        Assert.assertEquals( "ASYN_RELS{ClockRef:7fba35608a00}", relsPacket.toString());


    }

}
