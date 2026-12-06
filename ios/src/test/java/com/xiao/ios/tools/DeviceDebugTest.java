package com.xiao.ios.tools;

import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.goUtils.RSDDeviceTestHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;



public class DeviceDebugTest {
    private static Logger logger = LoggerFactory.getLogger(DeviceDebugTest.class);

    // TBD below iOS14

    @Test
    public void test_startServerWithPort() throws Exception {
        int port = 12346;
        var deviceId = "00008101-000D58161E03001E";
        DeviceDebug deviceDebug = new DeviceDebug(deviceId);
        deviceDebug.startDebugServer(port);

    }

    @Test
    public void test_run() throws Exception {

        var deviceId = "00008101-000D58161E03001E";
        DeviceDebug deviceDebug = new DeviceDebug(deviceId);
        String bundleId = "com.microfocus.flutterUicatalog";
        deviceDebug.run(bundleId);
    }

    @Test
    public void test_run17() throws Exception {
        var deviceId = "00008140-000C5C3C1EBB001C";
        String bundleId = "com.microfocus.flutterUicatalog";

        RsdDevice rsdDevice = prepareRSD(deviceId);

        try ( DeviceDebug deviceDebug = new DeviceDebug(rsdDevice)) {
            deviceDebug.run17(bundleId);

        }

    }

    // for iOS 17+ proxy
    @Test
    public void test_startServer() throws Exception {
        var deviceId = "00008140-000C5C3C1EBB001C";
        RsdDevice rsdDevice = prepareRSD(deviceId);

        try ( DeviceDebug deviceDebug = new DeviceDebug(rsdDevice)) {
            deviceDebug.startDebugServer();
        }

    }

    @Test
    public void test_startServer_debug() throws Exception {
        var deviceId = "00008140-000C5C3C1EBB001C";

        RsdDevice rsdDevice = prepareRSD(deviceId);

        try ( DeviceDebug deviceDebug = new DeviceDebug(rsdDevice)) {
            deviceDebug.startDebugServerDebug();
        }

    }

    private RsdDevice prepareRSD(String deviceId) throws Exception {
        RSDDeviceTestHelper.getSharedinstance().setClient(RSDDeviceTestHelper.Client.go);
        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(deviceId);

        Thread.sleep(1000);
        return rsdDevice;
    }

}
