package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdeviceactivationITCase {
    private static final Logger logger = LoggerFactory.getLogger("IdeviceactivationTest");

    @Test
    public void  test_tool() throws Exception {
        String udid = "00008110-001209113410401E";
        Ideviceactivation ideviceactivation = new Ideviceactivation(udid);

        ideviceactivation.state();
//        ideviceactivation.activate();
        ideviceactivation.deactivate();
    }
}
