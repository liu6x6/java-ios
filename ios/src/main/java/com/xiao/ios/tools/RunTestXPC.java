package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTTestException;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestRunner17;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class RunTestXPC extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(RunTestXPC.class);
    private String runnerBundleId = "com.apple.test.WebDriverAgentRunner-Runner";
    private RsdDevice rsdDevice;


    public RunTestXPC(RsdDevice rsdDevice) {
        super(rsdDevice);
        this.rsdDevice = rsdDevice;
        prepareDevice();
    }

    public void startTest() throws XCTTestException, IOException, DeviceScreenLockException {
        logger.info("Starting runTest on device {}, Runner = {}", deviceUDID, runnerBundleId);
        try (XCTestRunner17 xcTestRunner = new XCTestRunner17(deviceUDID)) {
            xcTestRunner.setDevice(this.device);
            xcTestRunner.setRsdDevice(this.rsdDevice);
            xcTestRunner.runTest(runnerBundleId);
        }
    }

    public void startTestWithBundleID(String bundleID) throws XCTTestException, IOException, DeviceScreenLockException {
        runnerBundleId = bundleID;
        startTest();
    }
}
