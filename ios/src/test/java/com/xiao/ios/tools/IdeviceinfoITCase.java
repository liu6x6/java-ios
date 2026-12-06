package com.xiao.ios.tools;

import org.testng.annotations.Test;

public class IdeviceinfoITCase {

    @Test
    public void test_info() {
        var uuid = "00008140-000C5C3C1EBB001C";
         Ideviceinfo info = new Ideviceinfo(uuid);
        info.getDeviceInfo();
    }
}
