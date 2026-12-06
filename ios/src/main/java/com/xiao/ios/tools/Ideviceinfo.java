package com.xiao.ios.tools;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.LockdownException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class Ideviceinfo extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(Ideviceinfo.class);

    public Ideviceinfo(String deviceUDID) {
        super(deviceUDID);
    }

    public NSDictionary readDeviceInfo() throws IOException, LockdownException {
        NSDictionary request = new NSDictionary();
        request.put("Request", "GetValue");
        lockdownClient.getLockdownStream().writeLockdownMessage(request);
        NSDictionary response = lockdownClient.getLockdownStream().readLockdownResponse();
        return (NSDictionary) response.get("Value");
    }

    public NSDictionary getDeviceInfo() {
        try {
            prepareLockdown();
            return readDeviceInfo();
        } catch (Exception e) {
            logger.error(String.valueOf(e));
        }
        return new NSDictionary();
    }

    public NSDictionary getSimpleDeviceInfo() {
        try {
            prepareLockdown(true);
            return readDeviceInfo();
        } catch (Exception e) {
            logger.error(String.valueOf(e));
        }
        return new NSDictionary();
    }

    private static void outputDictionary(NSDictionary dictionary) {
        for (String key : dictionary.allKeys()) {
            logger.info("{}: {}", key, dictionary.get(key));
        }
    }

    public static void deviceInfo(String deviceUDID) throws IOException {
        try (Ideviceinfo ideviceinfo = new Ideviceinfo(deviceUDID)) {
            outputDictionary(ideviceinfo.getDeviceInfo());
        }
    }
}
