package com.xiao.ios.remote;

import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.tools.IdevicescreenshotXPC;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.SystemUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;

public class EntranceTest {

    private static final Logger logger = LoggerFactory.getLogger(EntranceTest.class);

    private static final String configPath = "";
    @BeforeMethod
    public void setup() {

        if (SystemUtils.IS_OS_WINDOWS) {
            IosDeviceManager.shareInstance().setConfPath(configPath);
        } else  {
            IosDeviceManager.shareInstance().setConfPath(configPath);
        }

    }

    @Test
    public void test_getAdapters() throws IOException {
        Map<String, Enumeration<InetAddress>> addresses = Bonjour.getAdapters("");
        logger.info("adapters = {}",addresses.values());
    }

    @Test
    public void test_getAddress() throws IOException {
        List<String> addresses = Bonjour.getRemotedAddresses("");
        logger.info("addresses = {}", addresses);
    }

    @Test
    public void testBrowse() {
        try {
            Entrance.browse("");
        } catch (Exception e) {
            logger.error("Failed test browse!", e);
        }
    }

    @Test
    public void testBrowse_screenshotXPC() throws Exception {
        String uuid = "00008140-000C5C3C1EBB001C";
        Entrance.browse("");
        Entrance.addDevice(uuid, "");

        Thread.sleep(5000);

        RsdDevice rsdDevice = null;
        for (Map.Entry<String, RsdDevice> e : Entrance.getDeviceManager().entrySet()) {
            if (e.getValue().deviceUDID.equals(uuid)) {
                rsdDevice = e.getValue();
                break;
            }
        }
        if (rsdDevice == null) {
            logger.info("failed to create interface, rsdDevice is null");
            return;
        }


        try {
            IdevicescreenshotXPC screenshotting = new IdevicescreenshotXPC(uuid);
            byte[] imageData = screenshotting.takeScreenshot();
            File homeDir = FileUtils.getUserDirectory();
            String p1 = homeDir.getAbsolutePath() + File.separator + "Desktop" + File.separator + "test2.png";
            FileUtils.writeByteArrayToFile(new File(p1), imageData);
        } catch (Exception e) {
            logger.error("{} take screenshot failed: " , uuid);
        }
        Thread.sleep(10 * 1000);
    }
}
