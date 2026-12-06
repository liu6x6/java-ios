package com.xiao.ios.lockdown.lockdownService.powerAssertion;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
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

public class PowerAssertionClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(PowerAssertionClient.class);
    private static final String SERVICE_NAME = "com.apple.mobile.assertion_agent";

    private PowerAssertionClient(LockdownClient client) {
        super(client);
    }

    public static PowerAssertionClient create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create()) {
            LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
            return new PowerAssertionClient(client);
        }
    }

    public void createPowerAssertion(String type, String name, int timeout, String details) throws IOException, LockdownException {
        NSDictionary message = new NSDictionary();
        message.put("CommandKey", "CommandCreateAssertion");
        message.put("AssertionTypeKey", type);
        message.put("AssertionNameKey", name);
        message.put("AssertionTimeoutKey", new NSNumber(timeout));

        if (null != details) {
            message.put("AssertionDetailKey", details);
        }
        getLockdownStream().writePlist(message, true);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        logger.info("createPowerAssertion response = {}", response);
    }
}
