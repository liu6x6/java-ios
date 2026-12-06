package com.xiao.ios.screencapture.packet;

import com.xiao.ios.util.ByteArrayUtil;
import org.testng.annotations.BeforeMethod;

import java.io.File;

public class PacketBaseTest {
    protected String fixturesFolder;

    @BeforeMethod
    public void setUp() {
        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        fixturesFolder = mockResourcesPath + File.separator + "screencapture" + File.separator +  "packet" + File.separator +  "fixtures";
    }

    protected byte[] loadfromName(String name) {
        String file = fixturesFolder + File.separator + name;
        byte[] dat = ByteArrayUtil.readBytes(file);
        return dat.clone();
    }

}
