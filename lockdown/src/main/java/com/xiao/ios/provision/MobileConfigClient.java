package com.xiao.ios.provision;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;

import java.io.IOException;

public class MobileConfigClient {

    private static final String SERVICE_NAME = "com.apple.mobile.MCInstall";
    private final LockdownStream lockdownStream;

    MobileConfigClient(LockdownStream lockdownStream) {
        this.lockdownStream = lockdownStream;
    }

    public static MobileConfigClient create(MuxdClient client, MuxdDeviceInfos device) {
        LockdownStream lockdownStream = LockdownClient.connect(device, SERVICE_NAME,client);
        return new MobileConfigClient(lockdownStream);
    }

    public NSDictionary listProfiles() throws IOException, LockdownException {
        NSDictionary message = new NSDictionary();
        message.put("RequestType", "GetProfileList");
        lockdownStream.writeLockdownMessage(message);
        return lockdownStream.readLockdownResponse();
    }
}
