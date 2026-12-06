package com.xiao.ios.lockdown;

import com.dd.plist.NSDictionary;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class LockdownClientITCase {

    private LockdownClient client;
    private MuxdClient muxdClient;
    private MuxdDeviceInfos device;

    @BeforeMethod
    public void setUp() {
        muxdClient = new MuxdClient();
        if (muxdClient.listDevice().size() > 0) {
            device = muxdClient.listDevice().get(0);
        }
    }

    @Test
    void test_connect() throws Exception {
        if (null == device) {
            System.out.println("there is no device connected ");
            return;
        }
        LockdownClient client1 = LockdownClient.connect(muxdClient,device);

        Assert.assertNotNull(client1);

        NSDictionary request = new NSDictionary();
        request.put("Request","GetValue");

        client1.getLockdownStream().writePlist(request,true);

        NSDictionary response2 = (NSDictionary)client1.getLockdownStream().readPlist();

        NSDictionary value = (NSDictionary) response2.get("Value");
        String deviceInfo = value.toASCIIPropertyList();
        System.out.println(deviceInfo);
    }
}
