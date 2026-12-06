package com.xiao.ios.tools;

import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.io.File;

public class IdevicescreenshotITCase {
    private static final Logger logger = LoggerFactory.getLogger("IdevicescreenshotTest");

    @Test
    public void test_tool() throws Exception {

        Idevicescreenshot idevicescreenshot = new Idevicescreenshot("00008101-000D58161E03001E");
        byte[] imageData = idevicescreenshot.takeScreenshot();

        File homeDir = FileUtils.getUserDirectory();
        String p1 = homeDir.getAbsolutePath() + File.separator + "Desktop" + File.separator + "test2.png";
        FileUtils.writeByteArrayToFile(new File(p1), imageData);

    }
}
