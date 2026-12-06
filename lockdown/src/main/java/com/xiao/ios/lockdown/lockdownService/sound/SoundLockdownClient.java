package com.xiao.ios.lockdown.lockdownService.sound;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

// TBD not sure what's the right things to do
public class SoundLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(SoundLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.idamd";

    public SoundLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public static SoundLockdownClient create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient client = MuxdDeviceClientFactory.create()) {
            LockdownClient lockdownClient = LockdownClient.connectService(device, SERVICE_NAME,client);
            return new SoundLockdownClient(lockdownClient);
        }
    }

    public void enableSound() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put("Configuration Inquiry",new NSNumber(1));
        getLockdownStream().writePlist(request, true);
        NSDictionary response = (NSDictionary) getLockdownStream().readPlist();
        NSNumber v1 = (NSNumber) response.get("IDAM Configuration Active");
        NSNumber v2 = (NSNumber) response.get("Low End Hardware");
        logger.info("enableSound - IDAM Configuration Active: {}, Low End Hardware: {}", v1, v2);
    }

    public void disableSound() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put("Configuration Inquiry",new NSNumber(0));
        getLockdownStream().writePlist(request, true);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        NSNumber v1 = (NSNumber) response.get("IDAM Configuration Active");
        NSNumber v2 = (NSNumber) response.get("Low End Hardware");
        logger.info("disableSound - IDAM Configuration Active: {}, Low End Hardware: {}", v1, v2);
    }
}
