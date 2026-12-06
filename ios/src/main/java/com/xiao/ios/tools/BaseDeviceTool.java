package com.xiao.ios.tools;

import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.remote.RsdDevice;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class BaseDeviceTool implements Closeable {

    static Logger logger = LoggerFactory.getLogger(BaseDeviceTool.class);

    protected final String deviceUDID;
    protected MuxdDeviceInfos device;
    protected MuxdClient muxdClient;
    protected LockdownClient lockdownClient;

    protected final String host;
    protected final int port;
    protected LockdownStream rsdLockdownStream;
    protected RsdDevice rsdDevice;

    private final List<BaseLockdownClient> serviceClients = new ArrayList<>();

    public BaseDeviceTool(String deviceUDID) {
        this.deviceUDID = deviceUDID;
        this.host = null;
        this.port = -1;
    }

    public BaseDeviceTool(RsdDevice rsdDevice){
        this.deviceUDID = rsdDevice.deviceUDID;
        this.rsdDevice = rsdDevice;
        this.host = rsdDevice.tunnelAddress;
        this.port = rsdDevice.tunnelPort;
    }

    public LockdownClient getLockdownClient() {
        return this.lockdownClient;
    }

    public void prepareDevice() {
        if(this.device==null) {
            this.device = IosDeviceManager.shareInstance().getDevice(deviceUDID);

            if (device == null) {
                logger.error("ERROR device is not ready");
                return;
            }
            this.muxdClient = MuxdDeviceClientFactory.create(device.getUDID(), this.getClass().getSimpleName());
        }
    }

    public void prepareLockdown() throws IOException,LockdownException {
        prepareLockdown(false);
    }

    public void prepareLockdown(boolean noStart) throws IOException,LockdownException {
        if (lockdownClient==null && deviceUDID!=null) {
            prepareDevice();

            lockdownClient = LockdownClient.connect(this.muxdClient, device);
            if (!noStart) {
                lockdownClient.startSession();
            }
        }
        if (rsdLockdownStream ==null && host!=null) {
            rsdLockdownStream = RSDClient.createRSDLockdownStream(host, port, this.getClass().getSimpleName());
        }
    }

    public boolean checkVersionBiggerThan174() throws LockdownException, IOException {
        prepareLockdown();
        Version version = lockdownClient.getProductVersion();
        int major = version.getMajor();
        int minor = version.getMinor();
        if (major > 17) {
            return true;
        }
        return major == 17 && minor >= 4;
    }

    public void close() throws IOException {
        for (BaseLockdownClient cl : serviceClients) {
            cl.close();
        }
        serviceClients.clear();
        if (rsdLockdownStream != null) {
            rsdLockdownStream.close();
            rsdLockdownStream = null;
        }
        if (lockdownClient != null) {
            lockdownClient.close();
            lockdownClient = null;
        }
        if (muxdClient != null) {
            muxdClient.close();
            muxdClient = null;
        }
    }

    protected void addServiceClient(BaseLockdownClient cl) {
        serviceClients.add(cl);
    }
}
