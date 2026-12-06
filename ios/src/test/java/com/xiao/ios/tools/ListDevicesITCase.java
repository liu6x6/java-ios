package com.xiao.ios.tools;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

public class ListDevicesITCase {

    @Test
    public void  test_tool() throws Exception {
        Map<Integer, String> devices = (new ListDevices()).getDeviceMap();
        Assert.assertNotNull(devices);
    }
}