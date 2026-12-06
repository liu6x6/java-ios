package com.xiao.ios.tools;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.misagent.MisagentLockdownClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.provision.ProvisioningProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class Ideviceprovision extends BaseDeviceTool {

    private final MisagentLockdownClient misAgentClient;
    static Logger logger = LoggerFactory.getLogger(Ideviceprovision.class);

    public Ideviceprovision(String deviceUDID) throws DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        misAgentClient = MisagentLockdownClient.create(device, MuxdDeviceClientFactory.create(device.getUDID(), "Ideviceprovision"));
        addServiceClient(misAgentClient);
    }

    public boolean installProvision(String fileName) throws IOException, LockdownException {
        return misAgentClient.installProfile(fileName);
    }

    public List<ProvisioningProfile> getAllProvisions() throws IOException, LockdownException {
        return misAgentClient.copyAllProvision("CopyAll");
    }

    public ProvisioningProfile getAllProvisions(String deviceUDID) throws IOException, LockdownException {
        List<ProvisioningProfile> profiles = misAgentClient.copyAllProvision("CopyAll");
        logger.info("Get {} profiles", profiles.size());
        for (ProvisioningProfile p : profiles) {
            if (p.getUuid().equalsIgnoreCase(deviceUDID)) {
                return p;
            }
        }
        logger.info("Could not find the ProvisioningProfile = {}", deviceUDID);
        return null;
    }

    public void remove(String uuid) throws IOException, LockdownException {
        misAgentClient.removeProfile(uuid);
    }

    public void removeAll() throws IOException, LockdownException {
        misAgentClient.removeAll();
    }
}
