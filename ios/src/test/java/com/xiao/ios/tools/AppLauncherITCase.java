package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.LinkedList;

public class AppLauncherITCase {
    private static final Logger logger = LoggerFactory.getLogger("AppLauncherTest");

    @Test
    public void  test_AppLauncher() throws Exception {
        String bundleId = "com.hp.alm.HP4M-Agent";
        var uuid = "00008101-000D58161E03001E";
        AppLauncher appLauncher = new AppLauncher(uuid);
        appLauncher.launchApp(bundleId);
        int pid = appLauncher.getPid(bundleId);
        Assert.assertTrue(pid > 0);
//        appLauncher.killApp(pid);
    }

    @Test
    public static void test_runningAgent() throws Exception {
        String udid = "00008110-001209113410401E";
        String bundleId = "com.hp.alm.HP4M-Agent";
        AppLauncher launch = new AppLauncher(udid);

        LinkedList list = new LinkedList();
        list.add("UDID=1111");
        list.add("ConnectorURL=http://127.0.0.1:8080/hp4m-connector/rest/device");

        list.add("AutomationType=XCUITest");
        list.add("Config={\\\"SUPPORT_FOR_CHANGING_TIME\\\":false,\\\"AUTO_DISMISS_ALERTS_DURING_APP_LAUNCH\\\":false,\\\"PREVENT_AUTO_LOCK\\\":true,\\\"ENTER_KEYS_VIA_KEYBOARD_LOOKUP\\\":false,\\\"AUTO_DISMISS_SYSTEM_ALERTS\\\":false,\\\"USE_ACCESSIBILITY_ID_FOR_IN_APP\\\":true,\\\"PHONE_CALL_SUPPORT\\\":true}");

        launch.launchApp(bundleId, list);
    }
}