package com.xiao.ios.remote.services;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.util.UUID;

public class OpenstdiosocketTest {

    private static final Logger logger = LoggerFactory.getLogger(Openstdiosocket.class);

    @Test
    public void test1() throws Exception {
        String deviceUUId = "00008110-001209113410401E";
        var uuid = deviceUUId;

        RsdDevice rsdDevice = new RsdDevice("", deviceUUId);

        rsdDevice.tunnelAddress = "fdab:bff2:b907::1";
        rsdDevice.tunnelPort = 63934;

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


        Openstdiosocket openstdiosocket = new Openstdiosocket(rsdDevice);
        UUID uuid1 = openstdiosocket.read();
        logger.info("==== got UUID = {}",uuid1);

    }
}
