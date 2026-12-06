package com.xiao.ios.lockdown.lockdownService.pacp;

import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.IOException;

public class PacpClient extends BaseLockdownClient {

    private static final String SERVICE_NAME = "com.apple.pcapd";

    private PacpClient(LockdownClient client) {
        super(client);
    }

    public static PacpClient create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create()) {
            LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
            return new PacpClient(client);
        }
    }
}
