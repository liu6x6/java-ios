package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.installation.AppInfo;
import com.xiao.ios.lockdown.lockdownService.installation.InstallationProxyLockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.List;

public class Ideviceinstaller extends BaseDeviceTool {

    private final InstallationProxyLockdownClient installationProxyClient;
    private Logger additionaLogger;

    public Ideviceinstaller(String deviceUDID) throws DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        installationProxyClient = InstallationProxyLockdownClient.create(device, muxdClient);
        addServiceClient(installationProxyClient);
    }

    public List<AppInfo> listAllApps() throws IOException, LockdownException {
        return installationProxyClient.listApplications(false);
    }

    public List<AppInfo> listUserApps() throws IOException, LockdownException {
        return installationProxyClient.listApplications(true);
    }

    public void removeApp(String bundleId) throws IOException, DeviceScreenLockException {
        installationProxyClient.uninstallApp(bundleId);
    }

    public boolean installApp(String ipaPath) throws IOException, DeviceScreenLockException {
        return installationProxyClient.install(ipaPath);
    }

    public void setAdditionaLogger(Logger logger) {
        this.additionaLogger = logger;
        installationProxyClient.setAdditionaLogger(additionaLogger);

    }
}
