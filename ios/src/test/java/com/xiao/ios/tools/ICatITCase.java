package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class ICatITCase {
    private static final Logger logger = LoggerFactory.getLogger("iCatTest");

    @Test
    public void  test_tool() throws Exception {
        String udid = "00008101-001379212EE9003A";

        logger.info("Going to run java icat for device {}", udid);
        ICat iCat = new ICat(udid);
        iCat.runServer(12345);
    }
}
