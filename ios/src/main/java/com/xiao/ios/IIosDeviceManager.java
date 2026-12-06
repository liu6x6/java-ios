package com.xiao.ios;

import com.xiao.ios.lockdown.lockdownService.deviceproxy.CDTunnelPacket;
import com.xiao.ios.lockdown.lockdownService.installation.AppInfo;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.NoNetworkConnectionException;
import com.xiao.ios.tools.PortForwardUnit;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

public interface IIosDeviceManager {

    void addDeviceConnectedListener();

    Map<Integer, String> listDevice();

    MuxdDeviceInfos getDevice();

    MuxdDeviceInfos getDevice(String deviceUDID);

    void restartDevice(String deviceUDID) throws DeviceScreenLockException;

    void sleepDevice(String deviceUDID) throws IOException, DeviceScreenLockException;


    void shutdownDevice(String deviceUDID) throws IOException, DeviceScreenLockException;

    boolean installApp(String deviceUDID, String appPath) throws IOException;

    void uninstallApp(String deviceUDID, String bundleId) throws IOException;

    List<AppInfo> getInstalledApp(String deviceUDID, String type) throws IOException;

    List<AppInfo> getInstalledApp(String deviceUDID) throws IOException;

    void launchApp(String deviceUDID, String bundleId) throws IOException;

    void launchApp(String deviceUDID, String bundleId, List<String> args) throws IOException;

    void launchApp(String deviceUDID, String bundleId, List<String> args, boolean restart) throws IOException;

    void killApp(String deviceUDID, String bundleId) throws IOException, InstrumentsException, DeviceScreenLockException;

    int getPid(String deviceUDID, String bundleId) throws DeviceScreenLockException;

    Thread runTest(String deviceUDID);

    Thread runTestWithBundleID(String deviceUDID, String bundleID);

    PortForwardUnit startPortForward(String deviceUDID, int localPort, int devicePort);

    void mountDeveloperImage(String deviceUDID, String imagePath) throws IOException, LockdownException, NoNetworkConnectionException, DeviceScreenLockException;

    void pairRecordDevice(String deviceUDID);

    Map<String, String> getScreenInfo(String deviceUDID) throws DeviceScreenLockException;

    Map<String, Float> getBatteryInfo(String deviceUDID) throws DeviceScreenLockException;

    void addDocument(String deviceUDID, String bundleId, String filePath) throws DeviceScreenLockException;

    void downloadDocumentFolder(String deviceUDID, String target);

    void stopLocationSimulation(String deviceUDID);

    void setLocationSimulation(String deviceUDID, double latitude, double longitude);

    byte[] screenShot(String deviceUDID);

    <T> T readLockDownValue(String deviceUDID, String domain, String key);

    <T> void setLockdownValue(String deviceUDID, String domain, String key, T value) throws LockdownException;

    InputStream collectSystemLog(String deviceUDID) throws IOException, DeviceScreenLockException;

    LockdownClient prepareLockdown(MuxdDeviceInfos device, boolean simple) throws LockdownException,IOException;

    LockdownClient prepareLockdown(MuxdDeviceInfos device) throws LockdownException;

    public CDTunnelPacket getLockdownTunnelPacket(String uuid) throws IOException, LockdownException, DeviceScreenLockException;

    String getDeviceModelName(String deviceUDID) throws DeviceScreenLockException;
}
