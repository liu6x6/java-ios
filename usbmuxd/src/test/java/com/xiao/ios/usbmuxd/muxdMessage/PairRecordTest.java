package com.xiao.ios.usbmuxd.muxdMessage;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class PairRecordTest {

    private String plistPath;

    @BeforeMethod
    public void setUp() {
        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        plistPath = mockResourcesPath + File.separator + "record" + File.separator + "d89902fc8be6b3409c5edc43f2e610e9d5302024.plist";


    }


    @Test
    public void testPairRecord() throws Exception {
        PairRecord pr = PairRecord.readFromFile(plistPath);
        System.out.println(pr.toString());
        Assert.assertNotNull(pr);
    }
}
