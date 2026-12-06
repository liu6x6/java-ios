package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.rebootWaiter.RebootWaiter;

public class IdeviceReboot extends BaseDeviceTool {

    public IdeviceReboot(String deviceUDID) {
        super(deviceUDID);
        prepareDevice();
    }

    public void waitDeviceReboot() {
        RebootWaiter rebootWaiter = RebootWaiter.create(device, false);
        rebootWaiter.waitForReboot();
    }
}
