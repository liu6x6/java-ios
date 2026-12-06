package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTTestException;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestRunner;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class RunTest extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(RunTest.class);
    private String runnerBundleId = "com.apple.test.WebDriverAgentRunner-Runner";

    public RunTest(String deviceUDID) {
        super(deviceUDID);
        prepareDevice();
    }

    public void startTest() throws XCTTestException, IOException, DeviceScreenLockException {
        logger.info("Starting runTest on device {}, Runner = {}", deviceUDID, runnerBundleId);
        try (XCTestRunner xcTestRunner = new XCTestRunner(deviceUDID)) {
            xcTestRunner.setDevice(this.device);
            xcTestRunner.runTest(runnerBundleId);
        }
    }

    public void startTestWithBundleID(String bundleID) throws XCTTestException, IOException, DeviceScreenLockException {
        runnerBundleId = bundleID;
        startTest();
    }
}
