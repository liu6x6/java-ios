package com.xiao.ios.lockdown.lockdownService.arbitration;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class DtDeviceArbitrationClient extends BaseLockdownClient {
    private static final Logger logger = LoggerFactory.getLogger(DtDeviceArbitrationClient.class);
    private static final String SERVICE_NAME = "com.apple.dt.devicearbitration";
    private static final String COMMAND = "command";

    public static DtDeviceArbitrationClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient lockdownClient =  LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new DtDeviceArbitrationClient(lockdownClient);
    }

    private DtDeviceArbitrationClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public NSDictionary version() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(COMMAND,"version");
        getLockdownStream().writeLockdownMessage(request);
        return getLockdownStream().readLockdownResponse();
    }

    public boolean checkIn(String hostname) throws IOException, LockdownException {
        return checkIn(hostname,false);
    }

    public boolean checkIn(String hostname, boolean force) throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(COMMAND,"check-in");
        request.put("hostname",new NSString(hostname));
        if (force) {
            request.put(COMMAND,"force-check-in");
        }
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        return isResponseGood(response);
    }

    public void checkOut() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put(COMMAND,"check-out");
        getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = getLockdownStream().readLockdownResponse();
        logger.info("response = {}", response);
    }
}
