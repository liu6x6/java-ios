package com.xiao.ios.tools;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.io.File;

public class IdevicescreenshotXPCTest {

    private static final Logger logger = LoggerFactory.getLogger("IdevicescreenshotXPCTest");

    @Test
    public void  test_iOS17() throws Exception {
        String uuid = "00008140-000C5C3C1EBB001C";
        RsdDevice rsdDevice = new RsdDevice("", uuid);

        Entrance.addLockdownDevice(rsdDevice.deviceUDID);

        // wait the thread started
        Thread.sleep(3000);

        rsdDevice = Entrance.getDeviceManager().get(uuid);
        RemoteServiceDiscoveryService trustedRsd = new RemoteServiceDiscoveryService(rsdDevice.tunnelAddress, rsdDevice.tunnelPort);
        trustedRsd.connect();
//        JsonObject map_trusted = trustedRsd.getPeerInfo();
//        logger.info("peerinfo =  {}",map_trusted);

        Thread.sleep(3000);

        try {
            IdevicescreenshotXPC idevicescreenshot = new IdevicescreenshotXPC(uuid);
            byte[] imageData = idevicescreenshot.takeScreenshot();
            File homeDir = FileUtils.getUserDirectory();
            logger.info("home dir: {}", homeDir);
            String p1 = "/Users/xiao/Desktop" + File.separator + "test3.png";
            FileUtils.writeByteArrayToFile(new File(p1), imageData);
        } catch (Exception e) {
            logger.error("take screenshot failed: " + e, uuid);
        }
    }
}
