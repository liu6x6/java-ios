package com.xiao.ios.lockdown.lockdownService.heartbeat;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/*
Just a ping to lockdown service
Used to keep an active connection with lockdown
 */

public class HeartbeatLockdownClient extends BaseLockdownClient {
    private static final Logger logger = LoggerFactory.getLogger(HeartbeatLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.mobile.heartbeat";

    private HeartbeatLockdownClient(LockdownClient lockdownClient, MuxdDeviceInfos device) {
        super(lockdownClient);
        logger.info("Creating heartbeat lockdown client to {}", device);
    }

    public static HeartbeatLockdownClient create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create(device.getUDID(), "HeartbeatLockdownClient")) {
            LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
            return new HeartbeatLockdownClient(client,device);
        }
    }

    public void start(long interval) throws IOException, LockdownException {
        long startTime = System.currentTimeMillis();
        while (true) {
            NSDictionary resp = getLockdownStream().readLockdownResponse();
            logger.info("resp = {}", resp);
            if (interval !=0 && System.currentTimeMillis() >= startTime + interval) {
                logger.info("Time over after {} milliSeconds.", interval);
                break;
            }
            NSDictionary dictionary = new NSDictionary();
            dictionary.put("Command", "Polo");
            getLockdownStream().writePlist(dictionary, true);
            logger.info("Sending command:polo to lockdown.");
        }
        logger.info("Stop sending Heartbeat to lockdown.");
    }
}
