package com.xiao.ios.tools;


import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.goUtils.RSDDeviceTestHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class RunTestITCase {

    private static final Logger logger = LoggerFactory.getLogger(RunTestITCase.class);

    @Test
    public void  test_tool() throws Exception {
        var uuid = "";
        RunTest runTest = new RunTest(uuid);
        var bundleId = "com.apple.test.WebDriverAgentRunner-Runner";

//        bundleId = "com.apple.test.WebDriverAgentRunner-Runner-less15";
        runTest.startTestWithBundleID(bundleId);
        Thread.sleep(15* 1000);
//        runTest.close();
    }


    @Test
    public void  test_runner_16() throws Exception {

        var deviceId = "00008101-0004084126D0001E";
        var bundleId = "com.apple.test.WebDriverAgentRunner-Runner";

        RunTest runTest = new RunTest(deviceId);
//        bundleId = "com.apple.test.WebDriverAgentRunner-Runner-less15";
        runTest.startTestWithBundleID(bundleId);
        Thread.sleep(100* 1000);
//        runTest.close();
    }

    @Test
    public void  test_runner_iOS12() throws Exception {

        var deviceId = "00008020-00010C842678002E";
        var bundleId2 = "com.apple.test.WebDriverAgentRunner-Runner-less15";

        RunTest runTest = new RunTest(deviceId);
//        bundleId = "com.apple.test.WebDriverAgentRunner-Runner-less15";
        runTest.startTestWithBundleID(bundleId2);
        Thread.sleep(100* 1000);
//        runTest.close();
    }

    @Test
    public void  test_runner_iOS13() throws Exception {

        var deviceId = "09e94eab046c2ddd5ffbf8279fa9f0e69bc8f31e";
        var bundleId2 = "com.apple.test.WebDriverAgentRunner-Runner-less15";

        RunTest runTest = new RunTest(deviceId);
        runTest.startTestWithBundleID(bundleId2);
        Thread.sleep(100* 1000);
//        runTest.close();
    }

    @Test
    public void  test_runner_iOS14() throws Exception {

        var deviceId = "00008020-00010C842678002E";
        var bundleId2 = "com.apple.test.WebDriverAgentRunner-Runner-less15";

        RunTest runTest = new RunTest(deviceId);
//        bundleId = "com.apple.test.WebDriverAgentRunner-Runner-less15";
        runTest.startTestWithBundleID(bundleId2);
        Thread.sleep(100* 1000);
//        runTest.close();
    }

    @Test
    public void  test_runner_17() throws Exception {

        String uuid = "00008110-001209113410401E";
        var bundleId = "com.apple.test.WebDriverAgentRunner-Runner";


        RSDDeviceTestHelper.getSharedinstance().setClient(RSDDeviceTestHelper.Client.go);
        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(uuid);

        Thread.sleep(500);

        RunTestXPC runTest = new RunTestXPC(rsdDevice);
        runTest.startTestWithBundleID(bundleId);
        Thread.sleep(50* 1000);
    }

}
