package com.xiao.ios.tools;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.installation.InstallationProxyLockdownClient;
import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyResponse;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ApplicationListingChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ProcessControlChannel;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.Entrance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class AppLauncher extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(AppLauncher.class);

    private InstallationProxyLockdownClient installationProxyClient;
    private InstrumentsClient instrumentsClient;
    private ProcessControlChannel processControlChannel;
    private ApplicationListingChannel applicationListingChannel;
    private RsdDevice rsdDevice;

    public AppLauncher(String deviceUDID) {
        super(deviceUDID);
        prepareDevice();
    }

    private void prepareInstrumentsClients() throws DeviceScreenLockException {
        logger.info("do prepare instruments clients");
        try {
            this.rsdDevice = Entrance.getDeviceManager().get(deviceUDID);
            if (this.rsdDevice != null) {
                //iOS 17: get trusted tunnel rsd and get instrument service port
                if (this.rsdDevice.trustedRsd == null) {
                    this.rsdDevice.connectTrustedRsd();
                } else {
                    logger.info("RsdDevice = {}", this.rsdDevice);
                }
                var host = this.rsdDevice.trustedRsd.address;
                var port = this.rsdDevice.trustedRsd.getServicePort(Instruments.RSD_SERVICE_NAME);
                instrumentsClient = InstrumentsClient.create(device, host, port);
            } else {
                instrumentsClient = InstrumentsClient.create(device);
            }
            instrumentsClient.startHandshake();
            processControlChannel = instrumentsClient.registerChannel(ProcessControlChannel.class, Instruments.SERVICE.PROCESS_CONTROL);
            applicationListingChannel = instrumentsClient.registerChannel(ApplicationListingChannel.class, Instruments.SERVICE.APPLICATION_LISTING);
        } catch (RemoteServiceConnectionException e) {
            logger.error("RemoteServiceConnectionException caught!", e);
            Entrance.removeDevice(device.getUDID());
        } catch (IOException | InstrumentsException e) {
            logger.error("Could not start instrumentsClient!", e);
        }
    }

    private void clearInstrumentsClients() throws IOException {
        instrumentsClient.getControlChannel().cancelChannel(processControlChannel.getChannelCode());
        instrumentsClient.close();
        if (rsdDevice != null && rsdDevice.trustedRsd != null) {
            rsdDevice.trustedRsd.close();
        }
    }

    private void prepareInstallationProxyClient() throws DeviceScreenLockException {
        installationProxyClient = InstallationProxyLockdownClient.create(device, muxdClient);
    }

    private NSDictionary getAppInfo(String bundleId) throws IOException, LockdownException, DeviceScreenLockException {
        if (installationProxyClient == null) {
            prepareInstallationProxyClient();
        }
        NSArray bundleIds = new NSArray(new NSString(bundleId));
        InstallationProxyResponse response = installationProxyClient.lookup(bundleIds);
        if (response.lookupResult == null || !(response.lookupResult.containsKey(bundleId))) {
            throw new LockdownException("Not Found App: " + bundleId);
        }
        return (NSDictionary) response.lookupResult.get(bundleId);
    }

    public String getAppPath(String bundleId) throws IOException, LockdownException, DeviceScreenLockException {
        NSDictionary appInfo = getAppInfo(bundleId);
        return appInfo.get("Path").toJavaObject(String.class);
    }

    public void launchApp(String bundleId) throws IOException, InstrumentsException, DeviceScreenLockException {
        launchApp(bundleId, null);
    }

    public void launchApp(String bundleId, List<String> list) throws IOException, InstrumentsException, DeviceScreenLockException {
        if (instrumentsClient == null) {
            prepareInstrumentsClients();
        }
        NSArray args = (NSArray) NSObject.fromJavaObject(list == null ? List.of() : list);
        processControlChannel.launchSuspendedProcess(bundleId, new NSDictionary(), args);
    }

    public void launchApp(String bundleId, List<String> list, boolean restart) throws IOException, InstrumentsException, DeviceScreenLockException {
        logger.info("launch app with restart = {}", restart);
        if (instrumentsClient == null) {
            prepareInstrumentsClients();
        }
        NSArray args = (NSArray) NSObject.fromJavaObject(list == null ? List.of() : list);
        processControlChannel.launchSuspendedProcess(bundleId, new NSDictionary(), args);
    }

    public int getPid(String bundleId) throws IOException, InstrumentsException, DeviceScreenLockException {
        if (instrumentsClient == null) {
            prepareInstrumentsClients();
        }
        return processControlChannel.getPID(bundleId);
    }

    public String getAPPName(String bundleId) throws IOException, InstrumentsException, DeviceScreenLockException {
        if (applicationListingChannel == null) {
            prepareInstrumentsClients();
        }
        return applicationListingChannel.getAPPName(bundleId);
    }

    public void killApp(int pid) throws IOException, InstrumentsException, DeviceScreenLockException {
        if (instrumentsClient == null) {
            prepareInstrumentsClients();
        }
        processControlChannel.killPid(pid);
    }

    @Override
    public void close() throws IOException {
        logger.debug("AppLauncher AutoClose!");
        if (installationProxyClient != null) {
            installationProxyClient.close();
        }

        if (instrumentsClient != null) {
            clearInstrumentsClients();
        }

        if (processControlChannel != null) {
            processControlChannel.close();
        }

        if (applicationListingChannel != null) {
            applicationListingChannel.close();
        }
        super.close();
    }
}
