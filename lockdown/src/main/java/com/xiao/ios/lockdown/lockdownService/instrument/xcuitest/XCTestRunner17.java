package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.installation.InstallationProxyLockdownClient;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyResponse;
import com.xiao.ios.archive.NSMutableDictionary;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.services.AppServiceService;
import com.xiao.ios.remote.services.Openstdiosocket;
import com.xiao.ios.lockdown.lockdownService.instrument.TestManagerClient17;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.net.MalformedURLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class XCTestRunner17 implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(XCTestRunner17.class);

    private final String deviceUDID;
    private MuxdDeviceInfos device;

    private TestManagerClient17 testManagerClient1;
    private TestManagerClient17 testManagerClient2;

    private AppServiceService appServiceService;
    private Openstdiosocket openstdiosocket;


    private String testBundleId;
    private UUID sessionID;
    private XCTestConfiguration17 testConfiguration;

    private String appBundlePath;
    private String productModuleName;
    private String appContainerPath;
    private String cfBundleExecutable;

    private Version iosVersion;
    private RsdDevice rsdDevice;


    public XCTestRunner17(String deviceUDID) {
        this.deviceUDID = deviceUDID;
    }

    public void setDevice(MuxdDeviceInfos device) {
        this.device = device;
    }

    public void setRsdDevice(RsdDevice rsdDevice) {
        this.rsdDevice = rsdDevice;
    }

    public void run() throws DeviceScreenLockException, XCTTestException, IOException {
        runTest(this.testBundleId);
    }

    public void runTest(String testBundleId) throws XCTTestException, IOException, DeviceScreenLockException {
        this.testBundleId = testBundleId;
        sessionID = UUID.randomUUID();
        if (device == null) {
            throw new XCTTestException("XCTTestException: No available device: " + deviceUDID);
        }
        try {
            prepareLockdownService();
            prepareTestManagerClient();
            getAppInfo();

            prepareTestConfiguration();

            startTestManagerSession();

        } catch (InterruptedException e) {
            logger.error("runTest has been Interrupted");
            Thread.currentThread().interrupt();
        } catch (IOException | LockdownException | InstrumentsException | XPCException e) {
            throw new XCTTestException("Exception on runTest method!", e);
        } finally {
            close();
        }
    }

    private XCTCapabilities createLocalCapability() {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("XCTIssue capability",new NSNumber(1L));
        dictionary.put("daemon container sandbox extension",new NSNumber(1L));
        dictionary.put("delayed attachment transfer",new NSNumber(1L));
        dictionary.put("expected failure test capability",new NSNumber(1L));
        dictionary.put("request diagnostics for specific devices",new NSNumber(1L));
        dictionary.put("skipped test capability",new NSNumber(1L));
        dictionary.put("test case run configurations",new NSNumber(1L));
        dictionary.put("test iterations",new NSNumber(1L));
        dictionary.put("test timeout capability",new NSNumber(1L));
        dictionary.put("ubiquitous test identifiers",new NSNumber(1L));
        return new XCTCapabilities(dictionary);
    }

    private void prepareLockdownService() throws IOException, LockdownException {
        logger.debug("[XCTestRunner] {} Prepare the lockdown", deviceUDID);
        try (LockdownClient lockdownClient = LockdownClient.connect(
                MuxdDeviceClientFactory.create(deviceUDID, "XCTestRunner"), device)){
            lockdownClient.startSession();
            iosVersion = lockdownClient.getProductVersion();
        }
    }

    private void getAppInfo() throws IOException, LockdownException, DeviceScreenLockException {
        logger.info("[iOS] {} Going to create installationProxyClient",deviceUDID);
        // InstallationProxy
        try (var mClient = MuxdDeviceClientFactory.create(device.getUDID(), "XCTestRunner-AppInfo");
             var installationProxyLockdownClient = InstallationProxyLockdownClient.create(device, mClient)) {

            logger.info("[iOS] {} getAppInfo", deviceUDID);
            NSArray bundleIds = new NSArray(new NSString(testBundleId));
            InstallationProxyResponse response = installationProxyLockdownClient.lookup(bundleIds);
            if (response.lookupResult == null || !((response.lookupResult).containsKey(testBundleId))) {
                throw new LockdownException("Couldn't found App: " + testBundleId);
            }

            NSDictionary appInfo = (NSDictionary) response.lookupResult.get(testBundleId);
            appBundlePath = appInfo.get("Path").toString();
            cfBundleExecutable = appInfo.get("CFBundleExecutable").toString();
            productModuleName = cfBundleExecutable.replace("-Runner", "");
            appContainerPath = appInfo.get("Container").toString();
            logger.info("[iOS] {} clearInstallationProxyClient", deviceUDID);
        }
    }

    // iOS17+
//    need create a XCTestConfiguration
    private XCTestConfiguration17 createTestConfig() throws MalformedURLException {
        this.productModuleName = "WebDriverAgentRunner";

        String testBundleURL =  "PlugIns/WebDriverAgentRunner.xctest";
        XCTestConfiguration17 xcTestConfiguration = new XCTestConfiguration17(testBundleId, productModuleName, sessionID, testBundleURL,appBundlePath);
        xcTestConfiguration.checkPropertys();

        return xcTestConfiguration;
    }

    private void prepareTestConfiguration() throws IOException, LockdownException {
//        prepareTestConfigurationPath();
//        prepareXCTestConfiguration();
        testConfiguration = createTestConfig();
    }


    private void prepareTestManagerClient()  {
        logger.info("Prepare prepareTestManagerClient XPC for >= iOS17");
        try {

            if(rsdDevice == null) {
                logger.error("red device is null will be stop !");

            } else {
                //iOS 17: get trusted tunnel rsd and get instrument service port
                if(rsdDevice.trustedRsd == null) {
                    logger.info("RsdDevice doesn't have trustedRsd.");
                    rsdDevice.connectTrustedRsd();
                    logger.info("RsdDevice connected. {}", this.rsdDevice);
                } else {
                    logger.info("RsdDevice = {}", this.rsdDevice);
                }

                testManagerClient1 = TestManagerClient17.create(device, rsdDevice);
                testManagerClient1.startHandshake();

                testManagerClient2 = TestManagerClient17.create(device, rsdDevice);
                testManagerClient2.startHandshake();


            }
         } catch ( IOException | InstrumentsException e) {
            logger.error("Could not start TestManagerClients!", e);
        }
    }

    private void startTestManagerSession() throws IOException, InstrumentsException, InterruptedException, XPCException {
        testManagerClient1.createDefaultChannel();
        XCTCapabilities localcapablities = createLocalCapability();
        testManagerClient1.initiateSessionWithIdentifierAndCaps(sessionID,localcapablities);


        long testBundlePid  = launchTestBundle17();
        if (testBundlePid <= 0) {
            logger.error("ERROR can't launch {} on device {} ",testBundleId,deviceUDID);
            throw new InstrumentsException("ERROR can't launch " + testBundleId + "on device: " + deviceUDID);
        } else {
            logger.info("[iOS17] device:{} wda pid = {}",deviceUDID,testBundlePid);
        }

        // TM2 using a new one
        testManagerClient2.createDefaultChannel();

        testManagerClient2.initiateControlSessionWithCapabilities(new XCTCapabilities());
        testManagerClient2.authorizeTestSessionWithProcessID(testBundlePid);

        // testManager request for new channel
        testManagerClient1.setTestConfiguration(this.testConfiguration);

        testManagerClient1.forRequestChannel();

// wait for another 2 message ??
        testManagerClient1.waitSomeLogMessages();

//        Thread.sleep( 1000);
        openstdiosocket.continueReadData();

        testManagerClient1.startExecutingTestPlanWithProtocolVersion();
        testManagerClient1.dispatchMessages();

//        testManagerClient2.dispatchMessages();

    }

    // use the new appServiceService to start launch the WDA APP
private long launchTestBundle17() throws  IOException, XPCException, InterruptedException {
    assert (appBundlePath != null);
    assert (testBundleId != null);
    logger.info("launchTestBundle: {}",this.testBundleId);

    appServiceService = new AppServiceService(this.rsdDevice);

    String testBundlePath = appBundlePath + "/PlugIns/WebDriverAgentRunner.xctest";
    Map environment = createXCTestEnvironment(sessionID,testBundlePath);


    NSDictionary options = new NSMutableDictionary();
    options.put("ActivateSuspended", new NSNumber(1L));
    options.put("StartSuspendedKey", new NSNumber(0L));
    options.put("__ActivateSuspended",new NSNumber(1L));

//    Thread.sleep(500);
    openstdiosocket = new Openstdiosocket(rsdDevice);
    UUID stdioUUID = openstdiosocket.read();

    long pid = appServiceService.launchApp(testBundleId, List.of(),environment,stdioUUID,options);
    return pid;
}

    public static Map createXCTestEnvironment(UUID uuid,String testBundlePath) {

        Map env = new HashMap<String,Object>();
        env.put("CA_ASSERT_MAIN_THREAD_TRANSACTIONS","0");
        env.put("CA_DEBUG_TRANSACTIONS","0");
        env.put("DYLD_INSERT_LIBRARIES","/Developer/usr/lib/libMainThreadChecker.dylib");
        env.put("DYLD_FRAMEWORK_PATH","/System/Developer/Library/Frameworks");
        env.put("DYLD_LIBRARY_PATH","/System/Developer/usr/lib");
        env.put("MTC_CRASH_ON_REPORT", "1");
        env.put("NSUnbufferedIO","YES");
        env.put("OS_ACTIVITY_DT_MODE","YES");
        env.put("SQLITE_ENABLE_THREAD_ASSERTIONS","1");
        env.put("XCTestBundlePath",testBundlePath);
        env.put("XCTestConfigurationFilePath","");
        env.put("XCTestManagerVariant","DDI");
        env.put("XCTestSessionIdentifier",uuid.toString().toUpperCase());

        return env;
    }


    private void closeTestManager() throws IOException {
        testManagerClient1.close();
        testManagerClient2.close();
    }

    @Override
    public void close() throws IOException {
        try {
            openstdiosocket.close();
            appServiceService.close();
            closeTestManager();
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

}