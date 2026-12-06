package com.xiao.ios.tools;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.mobileActivation.MobileActivationLockdownClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;

// TBD
public class Ideviceactivation extends BaseDeviceTool {
    private static final Logger logger = LoggerFactory.getLogger(Ideviceactivation.class);

    private MobileActivationLockdownClient activationServiceClient;

    public Ideviceactivation(String deviceUDID) {
        super(deviceUDID);
        logger.info("create Ideviceactivation for device {}", deviceUDID);
    }

    public void activate() throws IOException, LockdownException, InterruptedException, DeviceScreenLockException {
        logger.info("Going to activate device {}", deviceUDID);
        prepareLockdown();
        activationServiceClient = new MobileActivationLockdownClient(device, this.lockdownClient);
        activationServiceClient.activate();
    }

    public void deactivate() throws IOException, LockdownException, DeviceScreenLockException {
        logger.info("Going to deactivate device {}", deviceUDID);
        activationServiceClient.deactivate();
    }

    // just need get the lockdown Value
    public String state() throws IOException, LockdownException {
        prepareLockdown();
        return lockdownClient.getValue("ActivationState");
    }
}
