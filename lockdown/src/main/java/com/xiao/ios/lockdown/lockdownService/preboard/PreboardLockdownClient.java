package com.xiao.ios.lockdown.lockdownService.preboard;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.IOException;

public class PreboardLockdownClient extends BaseLockdownClient {

    private static final String SERVICE_NAME = "com.apple.preboardservice_v2";

    private PreboardLockdownClient(LockdownClient client) {
        super(client);
    }

    public static PreboardLockdownClient create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create()) {
            LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
            return new PreboardLockdownClient(client);
        }
    }

    public NSDictionary createStashbag(String manifest) throws IOException, LockdownException {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("Command", "CreateStashbag");
        dictionary.put("Manifest", manifest);
        getLockdownStream().writePlist(dictionary, true);
        return (NSDictionary) getLockdownStream().readPlist();
    }

    public NSDictionary commit(String manifest) throws IOException, LockdownException {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("Command", "CommitStashbag");
        dictionary.put("Manifest", manifest);
        getLockdownStream().writePlist(dictionary, true);
        return (NSDictionary) getLockdownStream().readPlist();
    }

}
