package com.xiao.ios.tools;

import com.google.gson.JsonObject;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdeviceLocationITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdeviceLocationTest");

    @Test
    public void test_tool() throws Exception {
        var uuid = "";
        IdeviceLocation location = new IdeviceLocation(uuid);

        double latitude = 48.856614;
        double longitude = 23.3522219000000177;

        try {
            location.setLocation(latitude, longitude);
            Thread.sleep(5000);
            location.stop();
        } catch (Exception e) {
            logger.info(" Falied to setlocation for  Exception:", e);
        }
    }

    // test for iOS17
    @Test
    public void test_iOS17_by_tunnel() throws Exception {

        String uuid = "00008140-000C5C3C1EBB001C";
        RsdDevice rsdDevice = new RsdDevice("", uuid);

//        rsdDevice.tunnelAddress = "fd54:a3ea:6185:0:0:0:0:1";
//        rsdDevice.tunnelPort = 63228;
//        Entrance.updateDeviceManager(uuid, rsdDevice);

        Entrance.addLockdownDevice(uuid);
//        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice);
//        remoteTunnel.setUsingLockdown(true);
//        Thread thread = new Thread(remoteTunnel);
//        thread.start();
//        thread.join();

        Thread.sleep(3000);

        rsdDevice = Entrance.getDeviceManager().get(uuid);

        RemoteServiceDiscoveryService trustedRsd = new RemoteServiceDiscoveryService(rsdDevice.tunnelAddress, rsdDevice.tunnelPort);
        trustedRsd.connect();

        JsonObject map_trusted = trustedRsd.getPeerInfo();
        logger.info("peerinfo =  {}",map_trusted);

        IdeviceLocationXPC location = new IdeviceLocationXPC(rsdDevice);

        double latitude = 48.856614;
        double longitude = 23.3522219000000177;

        try {
            location.setLocation(latitude, longitude);
            Thread.sleep(5000);
            location.setLocation(latitude, longitude);

            location.stop();
        } catch (Exception e) {
            logger.info(" Falied to setlocation for  Exception:", e);
        }
    }
}
