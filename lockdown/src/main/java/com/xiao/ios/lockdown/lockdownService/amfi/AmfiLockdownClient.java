package com.xiao.ios.lockdown.lockdownService.amfi;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class AmfiLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(AmfiLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.amfi.lockdown";
    private static final String ERROR = "Error";
    private static final String ACTION = "action";
    private static final String DOMAIN = "com.apple.security.mac.amfi";
    private static final String DEVELOPER_MODE_STATUS = "DeveloperModeStatus";

    public AmfiLockdownClient(LockdownClient lockdownClient, MuxdDeviceInfos device) {
        super(lockdownClient);
        logger.info("Creating new Amfi lockdown client for device: {}", device);
    }

    public static AmfiLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client =  LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new AmfiLockdownClient(client, device);
    }

    public boolean getStatus() throws LockdownException {
        NSNumber res = getValue(DEVELOPER_MODE_STATUS, DOMAIN);
        logger.info("get com.apple.security.mac.amf res = {}" ,res.boolValue());
        return  res.boolValue();
    }

    public void disable() throws IOException, LockdownException {
        NSDictionary dictionary = new  NSDictionary();
        dictionary.put(ACTION, new NSNumber(2));
        getLockdownStream().writePlist(dictionary,true);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        logger.info("disable response = {}", response);
    }

    public void enable0() throws IOException, LockdownException {
        NSDictionary dictionary = new  NSDictionary();
        dictionary.put(ACTION, new NSNumber(0));
        getLockdownStream().writePlist(dictionary,true);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        logger.info("enable0 response = {}", response);
    }

    public void enable() throws IOException, LockdownException {
        NSDictionary dictionary = new  NSDictionary();
        dictionary.put(ACTION, new NSNumber(1));
        getLockdownStream().writePlist(dictionary,true);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        logger.info("enable response = {}", response);
        if(response.containsKey(ERROR)) {
            throw new LockdownException(response.get(ERROR).toString());
        }
    }

    // accept the system dialog about enable dev mode
    public void enable2() throws IOException, LockdownException {
        NSDictionary dictionary = new  NSDictionary();
        dictionary.put(ACTION, new NSNumber(2));
        getLockdownStream().writePlist(dictionary,true);
        NSDictionary response = (NSDictionary)getLockdownStream().readPlist();
        logger.info("enable2 response = {}", response);
        if(response.containsKey(ERROR)) {
            throw new LockdownException(response.get(ERROR).toString());
        }
    }
}
