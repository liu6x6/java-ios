package com.xiao.ios.lockdown.lockdownService.debug;

import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class DebugLockdownClient extends BaseLockdownClient {

    private static  final Logger logger = LoggerFactory.getLogger(DebugLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.debugserver.DVTSecureSocketProxy";
    public static  String SHIM_SERVICE_NAME   = "com.apple.internal.dt.remote.debugproxy";


    public DebugLockdownClient(BaseLockdownClient same) {
        super(same);
    }

    public DebugLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public DebugLockdownClient(LockdownStream lockdownStream) {
        super(lockdownStream);
    }

    public static DebugLockdownClient create(MuxdDeviceInfos device, RsdDevice rsdDevice) throws IOException {
        logger.info("Creating RSD lockdown stream to {}", device.getUDID());
        var host = rsdDevice.trustedRsd.address;
        var port = rsdDevice.trustedRsd.getServicePort(DebugLockdownClient.SHIM_SERVICE_NAME);
        LockdownStream lockdownStream = RSDClient.createRSDLockdownStream(host, port, "DebugLockdownClient");
        return new DebugLockdownClient(lockdownStream);
    }

    public static DebugLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new DebugLockdownClient(client);
    }


    @Override
    public LockdownStream getLockdownStream() {
        return super.getLockdownStream();
    }



}
