package com.xiao.ios.tools;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.sound.SoundLockdownClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.IOException;

public class IdeviceSound extends BaseDeviceTool {

    public IdeviceSound(String deviceUDID) {
        super(deviceUDID);
    }

    public void test() throws IOException, LockdownException, DeviceScreenLockException {
        prepareDevice();
        prepareLockdown();
        try (SoundLockdownClient soundClient = SoundLockdownClient.create(device)) {
            soundClient.enableSound();
        }
    }
}
