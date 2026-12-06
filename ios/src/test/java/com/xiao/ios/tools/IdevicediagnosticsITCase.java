package com.xiao.ios.tools;

import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdevicediagnosticsITCase {
    private static final Logger logger = LoggerFactory.getLogger("IdevicediagnosticsTest");

    @Test
    public void  test_iDeviceDiagnostics() throws DeviceScreenLockException {
        var uuid = "";
        Idevicediagnostics idevicediagnostics = new Idevicediagnostics(uuid);
        idevicediagnostics.init();
//        idevicediagnostics.restartDevice();
        idevicediagnostics.getScreenInfo();
        idevicediagnostics.getBatteryInfo();
    }
}