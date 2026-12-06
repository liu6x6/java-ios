package com.xiao.ios;

import com.xiao.ios.common.ConnectorHttpClients;
import com.xiao.ios.lockdown.lockdownService.deviceproxy.CDTunnelPacket;
import com.xiao.ios.lockdown.lockdownService.installation.AppInfo;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.location.LocationClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.NoNetworkConnectionException;
import com.xiao.ios.exceptions.QueryPersonalizationManifestException;
import com.xiao.ios.tools.*;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

public class IosDeviceManager implements IIosDeviceManager {


    private static final Logger logger = LoggerFactory.getLogger(IosDeviceManager.class);
    private static final String CONF_PATH = System.getProperty("home") + File.separator + "conf";
    private static final String DEVICE_LOG_PATH = "deviceLog";
    private static final String APP_LOG_PATH = "Logs";
    public static final ExecutorService executorService = Executors.newCachedThreadPool();
    private String confPath;

    private static IosDeviceManager instance;

    private IosDeviceManager() { // Utility
    }

    public static IosDeviceManager shareInstance() {
        if (null == instance) {
            synchronized (IosDeviceManager.class) {
                instance = new IosDeviceManager();
            }

        }
        return instance;
    }

    public void setConfPath(String path) {
        confPath = path;
    }

    public String getConfPath() {
        return null == confPath ? CONF_PATH : confPath;
    }

    public Supplier<CloseableHttpClient> getConnectorHttpClientSupplier() {
        return ConnectorHttpClients.getSupplier();
    }

    public void setConnectorHttpClientSupplier(Supplier<CloseableHttpClient> connectorHttpClientSupplier) {
        ConnectorHttpClients.setSupplier(connectorHttpClientSupplier);
    }

    @Override
    public void addDeviceConnectedListener() { // TBD
    }

    @Override
    public Map<Integer, String> listDevice() {
        return (new ListDevices()).getDeviceMap();
    }

    @Override
    public MuxdDeviceInfos getDevice() {
        List<MuxdDeviceInfos> devices = (new ListDevices()).getDeviceInfos();
        if (devices != null && !devices.isEmpty()) {
            return devices.get(0);
        }
        return null;
    }

    @Override
    public MuxdDeviceInfos getDevice(String deviceUDID) {
        List<MuxdDeviceInfos> devices = (new ListDevices()).getDeviceInfos();
        if (devices != null && !devices.isEmpty()) {
            for (MuxdDeviceInfos device : devices) {
                if (device.getUDID().equals(deviceUDID)) {
                    return device;
                }
            }
        }
        return null;
    }

    @Override
    public String getDeviceModelName(String deviceUDID) throws DeviceScreenLockException {
        try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceUDID)) {
            idevicediagnostics.init();
            return idevicediagnostics.getModelName();
        } catch (IOException e) {
            logger.error("{} [iOS] getDeviceModelName failed!", deviceUDID, e);
        }
        return "";
    }

    @Override
    public void restartDevice(String deviceUDID) throws DeviceScreenLockException {
        try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceUDID)) {
            idevicediagnostics.init();
            idevicediagnostics.restartDevice();
        } catch (IOException e) {
            logger.error("{} [iOS] Restart device failed!", deviceUDID, e);
        }
    }

    @Override
    public void sleepDevice(String deviceUDID) throws DeviceScreenLockException {
        try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceUDID)) {
            idevicediagnostics.init();
            idevicediagnostics.sleepDevice();
        } catch (IOException e) {
            logger.error("{} [iOS] Sleep device failed!", deviceUDID, e);
        }
    }

    @Override
    public void shutdownDevice(String deviceUDID) throws DeviceScreenLockException {
        try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceUDID)) {
            idevicediagnostics.init();
            idevicediagnostics.shutdownDevice();
        } catch (IOException e) {
            logger.error("{} [iOS] Shutdown device failed!", deviceUDID, e);
        }
    }

    @Override
    public boolean installApp(String deviceUDID, String appPath) throws IOException {
        try (Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceUDID)) {
            return ideviceinstaller.installApp(appPath);
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to install app.", deviceUDID, e);
            throw new IOException("Failed to install app.");
        }
    }

    @Override
    public void uninstallApp(String deviceUDID, String bundleId) throws IOException {
        try (Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceUDID)) {
            ideviceinstaller.removeApp(bundleId);
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to uninstall app.", deviceUDID, e);
            throw new IOException("Failed to uninstall app.");
        }
    }

    @Override
    public List<AppInfo> getInstalledApp(String deviceUDID, String type) throws IOException {
        try (Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceUDID)) {
            return ideviceinstaller.listUserApps();
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to get installed app.", deviceUDID, e);
            throw new IOException("Failed to get installed app.");
        }
    }

    @Override
    public List<AppInfo> getInstalledApp(String deviceUDID) throws IOException {
        try (Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceUDID)) {
            return ideviceinstaller.listUserApps();
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to get installed app.", deviceUDID, e);
            throw new IOException("Failed to get installed app.");
        }
    }

    @Override
    public void launchApp(String deviceUDID, String bundleId) throws IOException {
        try (AppLauncher appLauncher = new AppLauncher(deviceUDID)) {
            appLauncher.launchApp(bundleId);
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to launch app.", deviceUDID, e);
            throw new IOException("Failed to launch app.");
        }
    }

    @Override
    public void launchApp(String deviceUDID, String bundleId, List<String> args) throws IOException {
        try (AppLauncher appLauncher = new AppLauncher(deviceUDID)) {
            appLauncher.launchApp(bundleId, args);
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to launch app with args {}.", deviceUDID, args, e);
            throw new IOException("Failed to launch app with args.");
        }
    }

    @Override
    public void launchApp(String deviceUDID, String bundleId, List<String> args, boolean restart) throws IOException {
        try (AppLauncher appLauncher = new AppLauncher(deviceUDID)) {
            appLauncher.launchApp(bundleId, args, restart);
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to launch app with args {} and restart = {}.", deviceUDID, args, restart, e);
            throw new IOException("Failed to launch app with args and restart.");
        }
    }

    @Override
    public void killApp(String deviceUDID, String bundleId) throws IOException, InstrumentsException, DeviceScreenLockException {
        try (AppLauncher appLauncher = new AppLauncher(deviceUDID)) {
            int pid = appLauncher.getPid(bundleId);
            if (pid > 0) {
                appLauncher.killApp(pid);
            }
        }
    }

    @Override
    public int getPid(String deviceUDID, String bundleId) throws DeviceScreenLockException {
        int pid = 0;
        try (var appLauncher = new AppLauncher(deviceUDID)) {
            pid = appLauncher.getPid(bundleId);
        } catch (IOException | InstrumentsException e) {
            logger.error("{} [iOS] Failed to get PID for {}.", deviceUDID, bundleId, e);
        }
        return pid;
    }

    @Override
    public Thread runTest(String deviceUDID) {
        logger.info("Starting to run WDA test on device {}", deviceUDID);
        Thread runTestThread = new Thread(() -> {
            Thread.currentThread().setName("LibJava-RunTest-" + deviceUDID);
            try (RunTest runTest = new RunTest(deviceUDID)) {
                runTest.startTest();
            } catch (Exception e) {
                logger.error("Exception during runTest", e);
            }
        });
        runTestThread.start();
        return runTestThread;
    }

    @Override
    public Thread runTestWithBundleID(String deviceUDID, String bundleID) {
        logger.info("Starting to run WDA_Less15 test on device {}", deviceUDID);
        Thread runTestThread = new Thread(() -> {
            Thread.currentThread().setName("LibJava-RunTest-" + deviceUDID);
            try (RunTest runTest = new RunTest(deviceUDID)) {
                runTest.startTestWithBundleID(bundleID);
            } catch (Exception e) {
                logger.error("Exception during runTest", e);
            }
        });
        runTestThread.start();
        return runTestThread;
    }

    @Override
    public PortForwardUnit startPortForward(String deviceUDID, int localPort, int devicePort) {
        logger.info("Starting port forward {} <-> {} on device {}", localPort, devicePort, deviceUDID);
        PortForwardUnit portForwardUnit = new PortForwardUnit();
        PortForward portForward = new PortForward(deviceUDID, localPort, devicePort);
        portForwardUnit.setPortForward(portForward);
        portForward.start(portForwardUnit);
        return portForwardUnit;
    }

    @Override
    public void mountDeveloperImage(String deviceUDID, String imagePath) throws IOException, LockdownException, NoNetworkConnectionException, DeviceScreenLockException {
        logger.info("{} [iOS] Mounting DeveloperImage ......", deviceUDID);
        try (ImageMounter imageMounter = new ImageMounter(deviceUDID)) {
            if (imageMounter.isImageMounted()) {
                logger.info("{} [iOS] Image is already mounted!", deviceUDID);
            } else {
                imageMounter.mountImage(imagePath, false);
            }
        } catch (QueryPersonalizationManifestException e) {
            logger.info("{} [iOS] Requesting TSS ......", deviceUDID);
            try (ImageMounter imageMounterTSS = new ImageMounter(deviceUDID)) {
                imageMounterTSS.mountImage(imagePath, true);
            } catch (QueryPersonalizationManifestException ex) {
                throw new LockdownException(ex);
            } catch (NoSuchAlgorithmException ex) { // ignore
            }
        } catch (NoSuchAlgorithmException ex) { // ignore
        } catch (Exception ex) {
            throw ex;
        }
    }

    @Override
    public void pairRecordDevice(String deviceUDID) { // TBD
    }

    @Override
    public Map<String, String> getScreenInfo(String deviceUDID) throws DeviceScreenLockException {
        try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceUDID)) {
            idevicediagnostics.init();
            return idevicediagnostics.getScreenInfo();
        } catch (IOException e) {
            logger.error("{} [iOS] Could not get Screen info.", deviceUDID, e);
            return new HashMap<>();
        }
    }

    @Override
    public Map<String, Float> getBatteryInfo(String deviceUDID) throws DeviceScreenLockException {
        try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceUDID)) {
            idevicediagnostics.init();
            return idevicediagnostics.getBatteryInfo();
        } catch (IOException e) {
            logger.error("{} [iOS] Could not get battery info.", deviceUDID, e);
            return new HashMap<>();
        }
    }

    @Override
    public void addDocument(String deviceUDID,String bundleId, String filePath) throws DeviceScreenLockException {
        logger.info("{} [iOS] Upload file {} for app {}.", deviceUDID, filePath, bundleId);
        try (var ideviceAddDocument = new IdeviceAddDocument(deviceUDID,bundleId)){
            ideviceAddDocument.pushFileToDocument(filePath);
        } catch (IOException | LockdownException e) {
            logger.error("{} [iOS] Failed to upload file {} for app {}.", deviceUDID, filePath, bundleId);
        }
    }

    @Override
    public void downloadDocumentFolder(String deviceUDID, String target) { // TBD
    }

    public void stopLocationSimulation(String deviceUDID) {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LocationClient locationClient = LocationClient.create(device)) {
            locationClient.stop();
        } catch (Exception e) {
            logger.error("{} [iOS] Could not stop LocationSimulation.", deviceUDID, e);
        }
    }

    @Override
    public void setLocationSimulation(String deviceUDID, double latitude, double longitude) {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LocationClient locationClient = LocationClient.create(device)) {
            locationClient.setLocation(latitude, longitude);
        } catch (Exception e) {
            logger.error("{} [iOS] Could not start location ({}, {}).",deviceUDID, latitude, longitude, e);
        }
    }

    @Override
    public byte[] screenShot(String deviceUDID) {
        try (Idevicescreenshot idevicescreenshot = new Idevicescreenshot(deviceUDID)) {
            return idevicescreenshot.takeScreenshot();
        } catch (IOException e) {
            logger.error("{} [iOS] Failed to take screenShot.", deviceUDID, e);
            return new byte[0];
        }
    }

    @Override
    public <T> T readLockDownValue(String deviceUDID, String domain, String key) {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device)) {
          return lockdownClient.getValue(domain, key);
        } catch (Exception e) {
            logger.error("{} [iOS] Could not get lockdown Value = {}." , deviceUDID, key, e);
        }
        return null;
    }

    @Override
    public <T> void setLockdownValue(String deviceUDID, String domain, String key, T value) throws LockdownException {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device)) {
            lockdownClient.setValue(domain, key, value);
        } catch (Exception e) {
            logger.error("{} [iOS] Could not set lockdown Value = {}." , deviceUDID, key, e);
        }
    }

    @Override
    public CDTunnelPacket getLockdownTunnelPacket(String deviceUDID) throws IOException, LockdownException, DeviceScreenLockException {
        try (DeviceLockdownTunnel lockdownTunnel = new DeviceLockdownTunnel(deviceUDID)) {
            return lockdownTunnel.readServerAddressPacket();
        }
    }

    @Override
    public InputStream collectSystemLog(String deviceUDID) throws IOException, DeviceScreenLockException {
        IdeviceSyslog ideviceSyslog = new IdeviceSyslog(deviceUDID);
        ideviceSyslog.start();
        return ideviceSyslog.collectInputStream();
    }

    @Override
    public LockdownClient prepareLockdown(MuxdDeviceInfos device, boolean simple) throws LockdownException,IOException {
        LockdownClient lockdownClient = prepareLockdown(device);
        if (!simple) {
            lockdownClient.startSession();
        }
        return lockdownClient;
    }

    @Override
    public LockdownClient prepareLockdown(MuxdDeviceInfos device) throws LockdownException {
        return LockdownClient.connect(MuxdDeviceClientFactory.create(device.getUDID(), "prepareLockdown"), device);
    }

    public boolean isAssistiveTouchOpen(String deviceUDID) throws LockdownException, IOException {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            return lockdownClient.isAssistiveTouchOpen();
        }
    }

    public void openAssistiveTouch(String deviceUDID) throws LockdownException, IOException {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            lockdownClient.openAssistiveTouch(true);
        }
    }

    public void closeAssistiveTouch(String deviceUDID) throws LockdownException, IOException {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            lockdownClient.openAssistiveTouch(false);
        }
    }

    public boolean isVoiceOverOpen(String deviceUDID) throws LockdownException,IOException {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            return lockdownClient.isVoiceOverOpen();
        }
    }

    public void openVoiceOver(String deviceUDID) throws LockdownException,IOException  {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            lockdownClient.openVoiceOver(true);
        }
    }

    public void closeVoiceOver(String deviceUDID) throws LockdownException,IOException  {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            lockdownClient.openVoiceOver(false);
        }
    }

    public boolean isDarkModel(String deviceUDID) throws LockdownException,IOException  {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            return lockdownClient.isDarkModel();
        }
    }

    public void reverseDisplayModel(String deviceUDID) throws LockdownException,IOException  {
        MuxdDeviceInfos device = getDevice(deviceUDID);
        try (LockdownClient lockdownClient = prepareLockdown(device,false)) {
            lockdownClient.invertDisplayModule(true);
        }
    }

    private void collectDeviceLog(String deviceUdid, String bundleId, String logPath) throws IOException, LockdownException, DeviceScreenLockException {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        try (IdeviceAddDocument addDocument = new IdeviceAddDocument(deviceUdid, bundleId)) {
            for (int i = 0; i < 3; i++) {//collect latest 3 days logs
                LocalDate date = LocalDate.now().minusDays(i);
                String formattedDate = date.format(formatter);
                String fileName = formattedDate;
                String localFileName = fileName + ".log";
                String localFilePath = logPath + File.separator + localFileName;
                try {
                    // Using FileOutputStream
                    String remoteFile = APP_LOG_PATH + File.separator + fileName;
                    byte[] f = addDocument.pullFileFromDocument(remoteFile);
                    writeUsingFileOutputStream(f, localFilePath);
                    int index = 1;
                    boolean hasMore = true;
                    while (hasMore) {
                        fileName = String.format("%s_%d", formattedDate, index);
                        localFileName = fileName + ".log";
                        localFilePath = logPath + File.separator + localFileName;
                        try {
                            remoteFile = APP_LOG_PATH + File.separator + fileName;
                            f = addDocument.pullFileFromDocument(remoteFile);
                            writeUsingFileOutputStream(f, localFilePath);
                            index++;
                        } catch (IOException e) {
                            hasMore = false;
                        }
                    }
                } catch (IOException e) {
                    break;
                }
            }
        }
    }

    private static void writeUsingFileOutputStream(byte[] data, String filePath) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            fos.write(data);
        }
    }

    private static void createPathIfNotExists(String path) {
        File directory = new File(path);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }

    public void fetchDeviceLogsToPath(String deviceUDID, String logPath, List<String> appIds) {
        for (final String appId : appIds) {
            String deviceLogPath = logPath + File.separator + DEVICE_LOG_PATH;
            String deviceIDLogPath = deviceLogPath + File.separator + deviceUDID;
            String appLogPath = deviceIDLogPath + File.separator + appId;
            createPathIfNotExists(appLogPath);
            try {
                collectDeviceLog(deviceUDID, appId, appLogPath);
            } catch (Exception e) {
                logger.error("collect {} log failed: ", appId , e);
            }
        }
    }
}
