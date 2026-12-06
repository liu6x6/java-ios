package com.xiao.ios.tools;

import com.dd.plist.NSArray;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.goUtils.RSDDeviceTestHelper;
import org.testng.annotations.Test;

@Test(enabled = true)
public class InstrumentsContainerTest {

    @Test(enabled = false)
    public void  test_setLocation() throws Exception {
        String udid = "00008120-001E1C1802C0C01E";
        udid = "37318c8abb1c478a565bf4ce1046a530bd392655";
        InstrumentsContainer t1 = new InstrumentsContainer(udid);
        t1.prepareInstrumentsChannels();
        double latitude = 10.0;
        double longitude = 10.0;
        t1.setLocation(latitude,longitude);

        Thread.sleep(5 * 1000);
        t1.stopLocation();
    }

    @Test(enabled = false)

    public void  test_setLocation_iOS7() throws Exception {
        String udid = "00008110-001209113410401E";
        InstrumentsContainer t1 = new InstrumentsContainer(udid,true);
        t1.prepareInstrumentsChannels();
        double latitude = 110.01;
        double longitude = 10.021;
        t1.setLocation(latitude,longitude);

        Thread.sleep(5 * 1000);
        t1.stopLocation();
    }

    @Test(enabled = false)

    public void  test_stop_siulation_location_iOS7() throws Exception {
        String udid = "00008110-001209113410401E";
        InstrumentsContainer t1 = new InstrumentsContainer(udid,true);
        t1.prepareInstrumentsChannels();
        t1.stopLocation();
    }

    @Test(enabled = false)
    public void  test_list_dir() throws Exception {
        String udid = "00008120-001E1C1802C0C01E";
        udid = "37318c8abb1c478a565bf4ce1046a530bd392655";
        InstrumentsContainer t1 = new InstrumentsContainer(udid);
        t1.prepareInstrumentsChannels();

        var path = "/Applications/DemoApp.app";
        var list = t1.listDir(path);

        for (String s: list) {
            System.out.println(s);
        }

    }

    @Test(enabled = false)
    public void  test_list_dir_iOS17() throws Exception {
        String udid = "00008110-001209113410401E";
        InstrumentsContainer t1 = new InstrumentsContainer(udid,true);
        t1.prepareInstrumentsChannels();

        var path = "/Applications/DemoApp.app";
        path = "/Applications";
        var list = t1.listDir(path);

        for (String s: list) {
            System.out.println(s);
        }
    }

    @Test(enabled = false)

    public void  test_launch_app_iOS17() throws Exception {
        String udid = "00008110-001209113410401E";
        InstrumentsContainer t1 = new InstrumentsContainer(udid,true);
        t1.prepareInstrumentsChannels();

        var bundleId = "com.apple.mobilesafari";
        t1.launchApp(bundleId);

    }

    @Test(enabled = false)
    public void  test_iOS17_getPid() throws Exception {
        String udid = "00008110-001209113410401E";
        InstrumentsContainer t1 = new InstrumentsContainer(udid,true);
        t1.prepareInstrumentsChannels();

        var bundleId = "com.apple.mobilesafari";
//        bundleId = "com.hp.alm.HP4M-Agent";
        bundleId = "com.apple.test.WebDriverAgentRunner-Runner";
        t1.launchApp(bundleId);
        Thread.sleep(2000);
        var pid = t1.getPid(bundleId); // not work for safari
        System.out.println("pid = " + pid);

//       t1.killApp(pid);

    }

    @Test(enabled = true)
    public void  test_listprocess_iOS17() throws Exception {
        String udid = "00008110-001209113410401E";

        RSDDeviceTestHelper.getSharedinstance().setClient(RSDDeviceTestHelper.Client.go);
        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(udid);

        Thread.sleep(500);

        InstrumentsContainer t1 = new InstrumentsContainer(udid,true);
        t1.prepareInstrumentsChannels();
        NSArray array = t1.getAllProcess();



    }
}
