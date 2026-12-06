package com.xiao.ios.tools;

import com.xiao.ios.lockdown.LockdownException;

import java.io.IOException;

public class LockdownValue extends BaseDeviceTool {
    public LockdownValue(String deviceUDID) {
        super(deviceUDID);
    }

    public <T> T getValue(String key, String domain) throws IOException, LockdownException {
        prepareLockdown();
        return lockdownClient.getValue(key, domain);
    }
}
