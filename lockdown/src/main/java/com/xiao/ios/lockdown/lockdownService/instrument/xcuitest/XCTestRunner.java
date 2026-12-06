package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.afc.AfcLockdownClient;
import com.xiao.ios.lockdown.lockdownService.houseArrest.HouseArrestLockdownClient;
import com.xiao.ios.lockdown.lockdownService.installation.InstallationProxyLockdownClient;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyResponse;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.TestManagerClient;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSMutableDictionary;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ProcessControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.XCTestManagerIDEInterfaceChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.util.UUID;

public class XCTestRunner implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(XCTestRunner.class);

    private final String deviceUDID;
    private MuxdDeviceInfos device;
    // Instruments
    private InstrumentsClient instrumentsClient;
    // TestManager
    private TestManagerClient testManagerClient;
    private XCTestManagerIDEInterfaceChannel testManagerIDEInterfaceChannel;
    private ProcessControlChannel processControlChannel;

    private String testBundleId;
    private UUID sessionIdentifier;
    private XCTestConfiguration testConfiguration;
    // Paths on devices
    private String appBundlePath;
    private String testConfigurationFilePath;
    private String productModuleName;
    private String appContainerPath;
    private String cfBundleExecutable;

    private Version iosVersion;

    public XCTestRunner(String deviceUDID) {
        this.deviceUDID = deviceUDID;
    }

    public void setDevice(MuxdDeviceInfos device) {
        this.device = device;
    }

    public void runTest(String testBundleId) throws XCTTestException, IOException, DeviceScreenLockException {
        this.testBundleId = testBundleId;
        sessionIdentifier = UUID.randomUUID();
        if (device == null) {
            throw new XCTTestException("XCTTestException: No available device: " + deviceUDID);
        }
        try {
            prepareLockdownService(); // TBD for iOS17
            getAppInfo();
            prepareAndUploadTestConfiguration();
            prepareInstrumentsClients();
            startTestManagerSession();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | LockdownException | InstrumentsException e) {
            throw new XCTTestException("Exception on runTest method!", e);
        } finally {
            close();
        }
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

    private void prepareAndUploadTestConfiguration() throws IOException, LockdownException, XCTTestException, DeviceScreenLockException {
        prepareTestConfigurationPath();
        prepareXCTestConfiguration();
        // House Arrest & AFC
        try (HouseArrestLockdownClient houseArrestClient = HouseArrestLockdownClient.create(
                device,
                MuxdDeviceClientFactory.create(device.getUDID(), "XCTestRunner-HouseArrestLockdownClient"))) {
            AfcLockdownClient afcClient = houseArrestClient.openAppAFC(testBundleId, HouseArrestLockdownClient.AFCCommand.VendContainer);

            if (!uploadTestConfiguration(afcClient)) {
                throw new XCTTestException("XCTTestException: Failed to upload test configuration!");
            }
        }
    }

    private void prepareTestConfigurationPath() {
        testConfigurationFilePath = "/tmp/" + productModuleName + "-" + sessionIdentifier.toString().toUpperCase() + ".xctestconfiguration";
        logger.info("[iOS] {} prepareTestConfigurationPath testConfigurationFilePath = {}",deviceUDID, testConfigurationFilePath);
    }

    // TODO parameters
    private void prepareXCTestConfiguration() {
        logger.info("prepareXCTestConfiguration");
        String xctestBundleURL = "file://" + appBundlePath + "/PlugIns/" + productModuleName + ".xctest";
        testConfiguration = new XCTestConfiguration(XCTestConfiguration.VERSION_2, testBundleId, productModuleName, sessionIdentifier, xctestBundleURL);
    }

    private boolean uploadTestConfiguration(AfcLockdownClient afcClient) throws IOException {
        logger.info("UploadTestConfiguration to path: {}", testConfigurationFilePath);
        NSDictionary plist = NSKeyedArchiver.archive(testConfiguration);
        byte[] bytes = BinaryPropertyListWriter.writeToArray(plist);
        return afcClient.uploadFile(testConfigurationFilePath, bytes);
    }

    private void prepareInstrumentsClients() throws InstrumentsException, IOException, DeviceScreenLockException {
        logger.info("prepareInstrumentsClients");
        instrumentsClient = InstrumentsClient.create(device, MuxdDeviceClientFactory.create(deviceUDID, "XCTestRunner-InstrumentsClient"));
        instrumentsClient.startHandshake();

        processControlChannel = instrumentsClient.getControlChannel().requestChannel(
                ProcessControlChannel.class,
                Instruments.SERVICE.PROCESS_CONTROL,
                InstrumentsClient.ChannelCode.PROCESS_CONTROL);
    }

    // Creating channel dtxproxy:XCTestManager_IDEInterface:XCTestManager_DaemonConnectionInterface!
    // Calling _IDE_initiateControlSessionWithProtocolVersion:
    // Calling _IDE_initiateSessionWithIdentifier:forClient:atPath:protocolVersion:
    // Launching Test Runner App with launchSuspendedProcessWithDevicePath:bundleIdentifier:environment:arguments:options:
    // Start observing pid 1057.
    // Calling _IDE_authorizeTestSessionWithProcessID:
    private void startTestManagerSession() throws IOException, InstrumentsException, InterruptedException, DeviceScreenLockException {
        testManagerClient = TestManagerClient.create(device, MuxdDeviceClientFactory.create(deviceUDID, "XCTestRunner-TestManagerClient"));
        testManagerClient.startHandshake();

        int protocolVersion = XCTestManagerIDEInterfaceChannel.getProtocolVersion(iosVersion);
        testManagerIDEInterfaceChannel = testManagerClient.getControlChannel().requestChannel(
                XCTestManagerIDEInterfaceChannel.class,
                XCTestManagerIDEInterfaceChannel.SERVICE_NAME,
                XCTestManagerIDEInterfaceChannel.CHANNEL_CODE);

        int testBundlePid  = launchTestBundle();
        if (testBundlePid <= 0) {
            logger.error("ERROR can't launch {} on device {} ",testBundleId,deviceUDID);
            throw new InstrumentsException("ERROR can't launch " + testBundleId + "on device: " + deviceUDID);
        }

        if (iosVersion.getMajor() <= 11) {
            testManagerIDEInterfaceChannel.initiateControlSessionForTestProcess(testBundlePid, protocolVersion);
        } else {
            testManagerIDEInterfaceChannel.initiateControlSession(protocolVersion);
        }

        Thread waitingEnd = startObservingPidOnInstrument(testBundlePid);

        String clientId = sessionIdentifier.toString().toUpperCase();
        testManagerIDEInterfaceChannel.initiateSession(sessionIdentifier, clientId, "/Applications/Xcode.app/Contents/Developer/usr/bin/xcodebuild", protocolVersion);
        testManagerIDEInterfaceChannel.authorizeTestSession(testBundlePid);
        testManagerIDEInterfaceChannel.startExecutingTestPlan(protocolVersion);

        // Until end of WDA
        waitingEnd.join();
    }

    private int launchTestBundle() throws InstrumentsException, IOException {
        assert (appBundlePath != null);
        assert (testConfigurationFilePath != null);
        assert (testBundleId != null);
        logger.info("launchTestBundle: {}",this.testBundleId);

        // TODO use processControl to launch test bundle id
        String fullTestConfigurationFilePath = appContainerPath + testConfigurationFilePath;
        NSDictionary environment = new XCTestEnvironment(appBundlePath, fullTestConfigurationFilePath);

        NSArray arguments = new NSArray(new NSString("-NSTreatUnknownArgumentsAsOpen"),
                new NSString("NO"), new NSString("-ApplePersistenceIgnoreState"), new NSString("YES"));

        NSDictionary options = new NSMutableDictionary();
        options.put("ActivateSuspended", true); // TODO: false means make it foreground
        options.put("StartSuspendedKey", false);
        return (int) processControlChannel.launchSuspendedProcess("",testBundleId, environment, arguments, options);
    }

    private void clearInstrumentsClients() throws IOException {
        logger.info("Clear InstrumentsClients");
        instrumentsClient.getControlChannel().cancelChannel(processControlChannel.getChannelCode());
        instrumentsClient.close();
    }

    public void collectNewCrash() throws IOException, InstrumentsException {
        NSArray directories = new NSArray(new NSString("/var/mobile/Library/Logs/CrashReporter/"));
        NSArray matchingProcessNames = new NSArray(new NSString("xctest"), new NSString(cfBundleExecutable),
                new NSString("backboardd"), new NSString("SpringBoard"));
        testManagerIDEInterfaceChannel.collectNewCrashReportsIn(directories, matchingProcessNames);
    }

    private void clearTestManager() throws IOException {
        testManagerIDEInterfaceChannel.close();
        testManagerClient.close();
    }

    @Override
    public void close() throws IOException {
        try {
            clearTestManager();
            clearInstrumentsClients();
            processControlChannel.close();
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    private Thread startObservingPidOnInstrument(int testBundlePid) throws InstrumentsException {
        logger.debug("startObservingPidOnInstrument");
        processControlChannel.startObservingPid(testBundlePid);
        Thread testBundlePidObserveThread = new Thread(() -> {
            Thread.currentThread().setName("LibJava-ObservingPidOnInstrument-" + testBundleId);
            boolean keepRunning = true;
            while (keepRunning) {
                try {
                    DTXMessage m = instrumentsClient.getStream().readDTXMessage();
                    if (m != null && m.payloadObject.toString().equalsIgnoreCase("pidDiedCallback:")) {
                        // TODO
                        if (m.auxiliaryObjects instanceof NSArray) {
                            NSArray objs = (NSArray) m.auxiliaryObjects;
                            NSNumber pid = (NSNumber) objs.objectAtIndex(1);
                            logger.debug("get Pid = {}",pid.intValue());
                        } else  {
                            logger.debug("auxiliaryObjects is not array: {}",m.auxiliaryObjects);
                        }
                        keepRunning = false;
                    }
                } catch (IOException | InstrumentsException e) {
                    keepRunning = false;
                    logger.error("Could not read DTXMessage in thread: ObservingPidOnInstrument", e);
                }
            }
        });
        testBundlePidObserveThread.start();
        return testBundlePidObserveThread;
    }
}