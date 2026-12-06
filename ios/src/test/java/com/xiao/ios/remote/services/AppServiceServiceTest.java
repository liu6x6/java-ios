package com.xiao.ios.remote.services;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.archive.NSMutableDictionary;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestRunner17;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.goUtils.RSDDeviceTestHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AppServiceServiceTest {

    private static final Logger logger = LoggerFactory.getLogger(AppServiceServiceTest.class);

    private  RsdDevice rsdDevice;
    @BeforeMethod
    public void setup() throws Exception {
        String deviceUUId = "00008110-001209113410401E";
        var uuid = deviceUUId;

        RSDDeviceTestHelper.getSharedinstance().setClient(RSDDeviceTestHelper.Client.go);
        rsdDevice = RSDDeviceTestHelper.prepareRSDDevice(uuid);
    }

    @Test
    public void test_listApps() throws Exception {

        AppServiceService appServiceService = new AppServiceService(rsdDevice);
        appServiceService.listApps();
    }

    @Test
    public void test_launchApp() throws Exception {

        var bundleId = "com.hp.alm.HP4M-Agent";
        bundleId = "com.apple.test.WebDriverAgentRunner-Runner";
        AppServiceService appServiceService = new AppServiceService(rsdDevice);
        appServiceService.launchApp(bundleId);
//        appServiceService.listProcesses();

    }

    @Test
    public void test_launchAppWDA() throws Exception {
        String deviceUUId = "00008110-001209113410401E";
        var uuid = deviceUUId;

//        RsdDevice rsdDevice = new RsdDevice("", deviceUUId);
//
//        rsdDevice.tunnelAddress = "fd7a:cf3c:4ed8::1";
//        rsdDevice.tunnelPort = 63939;
//        rsdDevice.connectTrustedRsd();
//        Entrance.updateDeviceManager(uuid, rsdDevice);
//        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(uuid);


        // wait the thread started
//        Thread.sleep(300);
        var bundleId = "com.apple.test.WebDriverAgentRunner-Runner";
        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(uuid);

        AppServiceService appServiceService = new AppServiceService(rsdDevice);

        Openstdiosocket openstdiosocket = new Openstdiosocket(rsdDevice);
        UUID stdioUUID = openstdiosocket.read();


        UUID sessionID = UUID.randomUUID();
        String testBundlePath =  "/private/var/containers/Bundle/Application/77EF4F4D-D2C1-4B6A-AAB6-22305FA8AE8E/WebDriverAgentRunner-Runner.app/PlugIns/WebDriverAgentRunner.xctest";

        Map environment = XCTestRunner17.createXCTestEnvironment(sessionID,testBundlePath);

        List arguments = List.of(
                "-NSTreatUnknownArgumentsAsOpen",
                false,
                "ApplePersistenceIgnoreState",
                true
        );


        NSDictionary options = new NSMutableDictionary();
        options.put("ActivateSuspended", new NSNumber(1L)); // false means make it foreground
        options.put("StartSuspendedKey", new NSNumber(0L));
        options.put("__ActivateSuspended",new NSNumber(1L));


        long pid = appServiceService.launchApp(bundleId,List.of(),environment,stdioUUID,options);
        logger.info("got pid = {}",pid);


    }

    @Test
    public void test_listAllProcess() throws Exception {


        AppServiceService appServiceService = new AppServiceService(rsdDevice);
       List<String> list = appServiceService.listProcesses();
       logger.info("{}",list);

    }

}
