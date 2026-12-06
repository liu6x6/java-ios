package com.xiao.ios.tools;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.installation.InstallationProxyLockdownClient;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyResponse;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.*;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class InstrumentsContainer extends BaseDeviceTool {
    private static final Logger logger = LoggerFactory.getLogger(InstrumentsContainer.class);

    private InstrumentsClient instrumentsClient;
    private DeviceInfoChannel deviceInfoChannel;
    private ProcessControlChannel processControlChannel;
    private InstallationProxyLockdownClient installationProxyClient;
    private GraphicsOpenglChannel graphicsOpenglChannel;
    private MobilenotificationsChannel mobilenotificationsChannel;
    private SysmontapChannel sysmontapChannel;
    private ScreenshotChannel screenshotChannel;
    private LocationSimulationChannel simulationChannel;
    private boolean usingRSD = false;
    private RsdDevice rsdDevice;

    public InstrumentsContainer(String deviceUDID) {
        super(deviceUDID);
        prepareDevice();
    }

    public InstrumentsContainer(String deviceUDID, RsdDevice rsdDevice) {
        super(deviceUDID);
        prepareDevice();
        usingRSD = true;
        this.rsdDevice = rsdDevice;
    }

    public InstrumentsContainer(String deviceUDID, boolean usingRSD) {
        super(deviceUDID);
        prepareDevice();
        this.usingRSD = usingRSD;
    }

    public void prepareInstrumentsChannels() {
        try {
            if (usingRSD) {
                RsdDevice rsdDevice = Entrance.getDeviceManager().get(deviceUDID);
                if (rsdDevice.trustedRsd == null) {
                    rsdDevice.connectTrustedRsd();
                } else {
                    logger.info("RsdDevice = {}", rsdDevice);
                }
                instrumentsClient = InstrumentsClient.create(rsdDevice);
            } else  {
                instrumentsClient = InstrumentsClient.create(device);
            }
            deviceInfoChannel = instrumentsClient.registerChannel(DeviceInfoChannel.class, Instruments.SERVICE.DEVICE_INFO);
            processControlChannel = instrumentsClient.registerChannel(ProcessControlChannel.class, Instruments.SERVICE.PROCESS_CONTROL);
            simulationChannel = instrumentsClient.registerChannel(LocationSimulationChannel.class, Instruments.SERVICE.LOCATION_SIMULATION);

        } catch (Exception e) {
            logger.error("Could not start instrumentsClient.", e);
        }
    }

    public void closeInstrumentsClient() throws IOException {
        this.instrumentsClient.close();
    }

    private void prepareInstallationProxyClient() throws DeviceScreenLockException {
        installationProxyClient = InstallationProxyLockdownClient.create(device, MuxdDeviceClientFactory.create(device.getUDID(), "InstrumentsContainer"));
    }

    private NSDictionary getAppInfo(String bundleId) throws IOException, LockdownException, DeviceScreenLockException {
        NSArray bundleIds = new NSArray(new NSString(bundleId));
        if (installationProxyClient == null) {
            prepareInstallationProxyClient();
        }
        InstallationProxyResponse response = installationProxyClient.lookup(bundleIds);
        if (response.lookupResult == null || !(response.lookupResult.containsKey(bundleId))) {
            throw new LockdownException("Not Found App: " + bundleId);
        }
        return (NSDictionary) response.lookupResult.get(bundleId);
    }

    private String getAppPath(String bundleId) throws IOException, LockdownException, DeviceScreenLockException {
        NSDictionary appInfo = getAppInfo(bundleId);
        return appInfo.get("Path").toJavaObject(String.class);
    }

    public NSArray getAllProcess() throws IOException, InstrumentsException {
        if (deviceInfoChannel == null) {
            prepareInstrumentsChannels();
        }
        NSArray runningProcesses = deviceInfoChannel.getRunningProcesses();
        for (NSObject info : runningProcesses.getArray()) {
            NSDictionary processInfo = (NSDictionary) info;
            int pid = ((NSNumber) processInfo.get("pid")).intValue();
            String name = ((NSString) processInfo.get("name")).getContent();
            boolean isApplication = ((NSNumber) processInfo.get("isApplication")).boolValue();
            logger.info("PID: {}; name: {}; isApplication: {}", pid, name, isApplication);
        }
        return runningProcesses;
    }

    public void launchApp(String bundleId) throws IOException, LockdownException, InstrumentsException, DeviceScreenLockException {
        if (processControlChannel == null) {
            prepareInstrumentsChannels();
        }
        String path = getAppPath(bundleId);
        processControlChannel.launchSuspendedProcess(path, bundleId, new NSDictionary(), new NSArray(), new NSDictionary());
    }

    public int getPid(String bundleId) throws IOException, InstrumentsException {
        if (processControlChannel == null) {
            prepareInstrumentsChannels();
        }
        return processControlChannel.getPID(bundleId);
    }

    public void killApp(int pid) throws IOException, InstrumentsException {
        if (processControlChannel == null) {
            prepareInstrumentsChannels();
        }
        processControlChannel.killPid(pid);
    }

    public void getFPS() throws IOException, InstrumentsException {
        graphicsOpenglChannel.startReadFPS();
    }

    public void getAppStatusNotification() throws IOException, InstrumentsException {
        mobilenotificationsChannel.startReadMobileNotification();
    }

    public void getSysMonProcessAttributes() throws IOException, InstrumentsException {
        if (deviceInfoChannel == null) {
            prepareInstrumentsChannels();
        }
        deviceInfoChannel.sysmonProcessAttributes();
    }

    public void getSysMonSystemAttributes() throws IOException, InstrumentsException {
        deviceInfoChannel.sysmonSystemAttributes();
    }

    public void startSysMonTap() throws IOException, InstrumentsException, InterruptedException {
        sysmontapChannel.setConfig();
        sysmontapChannel.start();
        Thread.sleep(60000L);
        sysmontapChannel.stop();
    }

    public void traceCodeFile() throws IOException, InstrumentsException {
        if (deviceInfoChannel == null) {
            prepareInstrumentsChannels();
        }
        deviceInfoChannel.traceCodesFileMap();

    }

    public void screenShot() throws IOException, InstrumentsException {
        screenshotChannel.getScreenshot();
    }

    public List<String> listDir(String path) throws IOException, InstrumentsException {
        return deviceInfoChannel.listDirectory(path);
    }

    public void setLocation(double latitude, double longitude) throws IOException, InstrumentsException {
        simulationChannel.setLoation(latitude,longitude);
    }

    public void stopLocation() throws IOException, InstrumentsException {
        simulationChannel.stop();
    }
}
