package com.xiao.idb;


import com.xiao.idb.utils.MyLogger;
import com.xiao.idb.utils.XPCHelper;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTTestException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.tools.RunTest;
import com.xiao.ios.tools.RunTestXPC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.IOException;

@CommandLine.Command(
        name = "runtest",
        description = "start WDA Runner"
)
public class RunTestCommand extends BaseCommand {

    @CommandLine.Parameters(
            paramLabel = "RUNNER_BUNDLEID",
            description = "the runner's bundleId, if not will just launch com.apple.test.WebDriverAgentRunner-Runner",
            arity = "0..1"
    )
    private String bundleId;
    private static final Logger logger = LoggerFactory.getLogger(RunTestCommand.class);

    @Override
    public void run() {
        super.run();
        if (null == bundleId) {
            bundleId = "com.apple.test.WebDriverAgentRunner-Runner";
        }

        runTest();
    }

    public void runTest() {
        if (XPCHelper.isVersionGreatThan17(deviceId)) {
            RsdDevice rsdDevice =  XPCHelper.prepareXPC(deviceId);
            try ( RunTestXPC runTestXPC = new RunTestXPC(rsdDevice)){
                runTestXPC.startTestWithBundleID(bundleId);
            } catch (XCTTestException | IOException | DeviceScreenLockException  e) {
                MyLogger.logError("could not start runtestXPC");
                logger.error("",e);
            }
        } else {

            try ( RunTest runTest = new RunTest(deviceId)){
                runTest.startTestWithBundleID(bundleId);
            } catch (XCTTestException | IOException | DeviceScreenLockException  e) {
                MyLogger.logError("could not start runtest");
                logger.error("",e);

            }
        }

    }
}
