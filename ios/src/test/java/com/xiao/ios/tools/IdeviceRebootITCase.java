package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdeviceRebootITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdeviceRebootTest");

    @Test
    public void  test_tool() throws Exception {
        String udid = "00008101-0004084126D0001E";
        IdeviceReboot reboot = new IdeviceReboot(udid);
//        Idevicediagnostics idevicediagnostics = new Idevicediagnostics(udid);
//        idevicediagnostics.restartDevice();

        reboot.waitDeviceReboot();
    }
}
