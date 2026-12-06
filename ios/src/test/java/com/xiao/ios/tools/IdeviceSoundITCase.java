package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdeviceSoundITCase {
    private static final Logger logger = LoggerFactory.getLogger("iCatTest");

    @Test
    public void  test_tool() throws Exception {
        IdeviceSound ideviceSound = new IdeviceSound("");
        ideviceSound.test();

    }
}
