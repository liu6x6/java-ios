package com.xiao.ios.remote.services;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RemoteXPCConnection;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

public class DeviceInfoTest {

    private static final Logger logger = LoggerFactory.getLogger(DeviceInfoTest.class);
    // better to use the pymobildevice3 or go-iOS to test it
    // start the tunnel first


    @Test(enabled = false)
    public void test_buildRequest() throws Exception {
        Map input = new HashMap();
        String Feature_GetDispalyInfo = "com.apple.coredevice.feature.getdisplayinfo";

        Map request = CoreDeviceService.buildRequest(Feature_GetDispalyInfo,input);

        RemoteXPCConnection connection = new RemoteXPCConnection("", 1);
        connection.sendRequest(request,true);

    }

    @Test
    public void test_coreDevice() throws Exception{
        String deviceUUId = "00008140-000C5C3C1EBB001C";
        var uuid = deviceUUId;

        RsdDevice rsdDevice = new RsdDevice("", deviceUUId);

        rsdDevice.tunnelAddress = "fdbb:f068:fefa::1";
        rsdDevice.tunnelPort = 63270;

        rsdDevice.connectTrustedRsd();
        Entrance.updateDeviceManager(uuid, rsdDevice);


//        Entrance.addLockdownDevice(rsdDevice.deviceUDID);
//        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice);
//        remoteTunnel.setUsingLockdown(true);
//        Thread thread = new Thread(remoteTunnel);
//        thread.start();
//        thread.join();

        // wait the thread started
        Thread.sleep(300);
//
//        rsdDevice = Entrance.getDeviceManager().get(uuid);
//        RemoteServiceDiscoveryService trustedRsd = new RemoteServiceDiscoveryService(rsdDevice.tunnelAddress, rsdDevice.tunnelPort);
////        trustedRsd.connect();
//        JsonObject map_trusted = trustedRsd.getPeerInfo();
//        logger.info("peerinfo =  {}",map_trusted);

//        IosDeviceManager.shareInstance().launchApp(uuid, "com.apple.test.WebDriverAgentRunner-Runner");

//        Thread.sleep(5000);
        DeviceInfoService deviceInfoService = new DeviceInfoService(rsdDevice);
//        deviceInfo.getDisplayInfo();
//
//        deviceInfo.getDeviceInfo();
//        deviceInfo.getlockstate();
//        deviceInfo.querymobilegestalt();

    }



}
