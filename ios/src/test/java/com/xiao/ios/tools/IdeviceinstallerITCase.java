package com.xiao.ios.tools;

import com.xiao.ios.IosDeviceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

public class IdeviceinstallerITCase {
    private static final Logger logger = LoggerFactory.getLogger("IdeviceinstallerTest");

    private String deviceUDID =  "00008101-0004084126D0001E";
    @Test
    public void  test_iDeviceInstaller() throws Exception {
        String bundleId  = "com.test.app";
        String appPath = "~/test.ipa";

        Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceUDID);


    }

    @Test
    public void  test_uninstall() throws Exception {
        String bundleId  = "com.test.app";
        String appPath = "~/test.ipa";
        IosDeviceManager.shareInstance().uninstallApp(deviceUDID, bundleId);

        Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceUDID);
        ideviceinstaller.installApp(appPath);
            ideviceinstaller.removeApp(bundleId);


    }
}