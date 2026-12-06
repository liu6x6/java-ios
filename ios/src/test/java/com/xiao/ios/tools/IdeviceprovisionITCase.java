package com.xiao.ios.tools;

import com.xiao.ios.provision.ProvisioningProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.util.List;

public class IdeviceprovisionITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdeviceprovisionTest");

    @Test
    public void  test_tool() throws Exception {
        var uuid = "00008140-000C5C3C1EBB001C";

        try (Ideviceprovision ideviceprovision = new Ideviceprovision(uuid)) {
            List<ProvisioningProfile> profiles = ideviceprovision.getAllProvisions();
            ideviceprovision.removeAll();
        }

    }
}
