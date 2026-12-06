package com.xiao.ios.remote;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.services.CoreDeviceTunnelService;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import com.xiao.ios.tools.AppLauncher;
import com.xiao.ios.tools.IdevicescreenshotXPC;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang.SystemUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;

@Test(enabled = true)
public class RemoteTunnelTest {

    private static Logger logger = LoggerFactory.getLogger(RemoteTunnelTest.class);
    private static String CONF_PATH = "/opt/";

    RsdDevice rsdDevice;
    Gson gson;
    @BeforeMethod
    public void setup() throws IOException {
        gson =  new GsonBuilder().setPrettyPrinting().create();

        var udid = "00008110-001209113410401E";

        var address = "fe80:0:0:0:7dac:601a:67e7:9736%eth1";
        address = "fe80:0:0:0:d853:4ff:fe8f:8c75%en17"; // Mac

        rsdDevice = new RsdDevice(address,udid);

        if (SystemUtils.IS_OS_WINDOWS) {
            IosDeviceManager.shareInstance().setConfPath(CONF_PATH);
        } else  {
            IosDeviceManager.shareInstance().setConfPath(CONF_PATH);
        }
        Entrance.sendRemotedIfRequired("STOP");
    }

    @AfterMethod
    public void cleanup() throws IOException {
        Entrance.sendRemotedIfRequired("CONT");
        gson = null;

    }

    @Test(enabled = false)
    public void test_58783_getPeerInfo() throws Exception {

        var win =  new String[] {
                "fe80:0:0:0:7dac:601a:67e7:9736%eth1",
                "fe80:0:0:0:d5c6:3135:4956:a71f%eth6",
                "fe80::d56c:3135:4956:a71f%14",
                "fe80::7dac:601a:67e7:9736%6",
        };

        var address = new String[]{
//                "fe80:0:0:0:846b:71ff:fe6d:e905%en13", //Mac
                "fe80:0:0:0:d853:4ff:fe8f:8c75%en17"
        };
        Entrance.sendRemotedIfRequired("STOP");

        for (String a : address) {
            try (RemoteServiceDiscoveryService remoteServiceDiscoveryService = new RemoteServiceDiscoveryService(a, 58783)) {
                remoteServiceDiscoveryService.connect();
                logger.info("Peerinfo from 58783 is \n {}", remoteServiceDiscoveryService.getPeerInfo().toString());
            } catch (Exception e) {
                e.printStackTrace();
            }

        }
        Entrance.sendRemotedIfRequired("CONT");
    }

    @Test(enabled = false)
    public void test_58783_TCP_trust_getPeerInfo() throws Exception {
        var address = "fe80:0:0:0:846b:71ff:fe6d:e905%en13";

        RemoteServiceDiscoveryService remoteServiceDiscoveryService = new RemoteServiceDiscoveryService(address, 58783);
        remoteServiceDiscoveryService.connect();

//        Map<String,Object> map = remoteServiceDiscoveryService.getPeerInfo();

        // Convert HashMap to JSON
//        String jsonString = gson.toJson(map);
//        logger.info("Peerinfo from 58783 is \n {}",jsonString);
        String deviceUDID = remoteServiceDiscoveryService.getDeviceUDID();

        // start Second server

        int tunnelServicePort = remoteServiceDiscoveryService.getServicePort(CoreDeviceTunnelService.SERVICE_NAME);
        RsdDevice rsdDevice2 = new RsdDevice(address, deviceUDID);
        rsdDevice2.tunnelServicePort = tunnelServicePort;

        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice2);
        Thread thread = new Thread(remoteTunnel);
        thread.start();
        thread.join();


        // wait the thread started
        Thread.sleep(200);

//        rsdDevice2.connectTrustedRsd();
//        Map<String,Object> map_trusted = rsdDevice2.trustedRsd.getPeerInfo();
//
//        String trustedPeerinfo = gson.toJson(map_trusted);
//        logger.info("trusted PeerInfo  is \n {}",trustedPeerinfo);

    }

    @Test(enabled = true)
    public void test_Trust_turnnel_getPeerInfo() throws Exception {
        // worked with
        //  log stream --debug --info --predicate 'eventMessage LIKE "*Tunnel established*" OR eventMessage LIKE "*for server port*"'
        var address = "fd1d:2af5:f945::1";
        int port = 51730;

            try {
                RemoteServiceDiscoveryService remoteServiceDiscoveryService = new RemoteServiceDiscoveryService(address,port);
                remoteServiceDiscoveryService.connect();

                JsonObject map = remoteServiceDiscoveryService.getPeerInfo();
                Gson gson =  new GsonBuilder().setPrettyPrinting().create();

                // Convert HashMap to JSON
                String jsonString = gson.toJson(map);

                logger.info("Peerinfo from server {}:{} is \n {}",address,port,jsonString);

            } catch (Exception e) {
                e.printStackTrace();
            }

    }

    @Test (enabled = false)
    public void test_remote_LockdownTunnel() throws InterruptedException, IOException, InstrumentsException, DeviceScreenLockException {

        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice);
        remoteTunnel.setUsingLockdown(true);
        Thread thread = new Thread(remoteTunnel);
        thread.start();
        thread.join();

        // wait the thread started
        Thread.sleep(3000);

        RemoteServiceDiscoveryService trustedRsd = new RemoteServiceDiscoveryService(rsdDevice.tunnelAddress, rsdDevice.tunnelPort);
        trustedRsd.connect();

//         Map<String,Object> map_trusted = trustedRsd.getPeerInfo();
//
//        String trustedPeerinfo = gson.toJson(map_trusted);
//        logger.info("trusted PeerInfo  is \n {}",trustedPeerinfo);

        var udid = "00008110-001209113410401E";

//        Entrance.addLockdownDevice(rsdDevice.deviceUDID);
        Entrance.updateDeviceManager(udid,rsdDevice);

        // launch WDA
        AppLauncher appLauncher = new AppLauncher(udid);
        var bundleId = "com.apple.test.WebDriverAgentRunner-Runner";
        appLauncher.launchApp(bundleId);


        Thread.sleep(200 * 1000);


    }



    @Test (enabled = false)
    public void test_remote_LockdownTunnel2() throws InterruptedException, IOException, InstrumentsException, DeviceScreenLockException {


        Entrance.addLockdownDevice(rsdDevice.deviceUDID);

        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice);
        remoteTunnel.setUsingLockdown(true);
        Thread thread = new Thread(remoteTunnel);
        thread.start();
        thread.join();

        // wait the thread started
        Thread.sleep(3000);

        var udid = "00008120-0016250E34D8201E";

        rsdDevice = (RsdDevice) Entrance.getDeviceManager().get(udid);

        RemoteServiceDiscoveryService trustedRsd = new RemoteServiceDiscoveryService(rsdDevice.tunnelAddress, rsdDevice.tunnelPort);
        trustedRsd.connect();

         JsonObject map_trusted = trustedRsd.getPeerInfo();

        String trustedPeerinfo = gson.toJson(map_trusted);
        logger.info("trusted PeerInfo  is \n {}",trustedPeerinfo);

        // launch WDA
        AppLauncher appLauncher = new AppLauncher(udid);
        var bundleId = "com.apple.test.WebDriverAgentRunner-Runner";
        appLauncher.launchApp(bundleId);


        Thread.sleep(200 * 1000);

    }

    @Test (enabled = true)
    public void test_remote_LockdownTunnel_screenshot() throws Exception {

        Entrance.addLockdownDevice(rsdDevice.deviceUDID);

        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice);
        remoteTunnel.setUsingLockdown(true);
        Thread thread = new Thread(remoteTunnel);
        thread.start();
        thread.join();
        // wait the thread started
        Thread.sleep(3000);

        var udid = "00008110-001209113410401E";


        try {
            IdevicescreenshotXPC idevicescreenshot = new IdevicescreenshotXPC(udid);
            byte[] imageData = idevicescreenshot.takeScreenshot();

            File homeDir = FileUtils.getUserDirectory();
            String p1 = homeDir.getAbsolutePath() + File.separator + "Desktop" + File.separator + "test1.png";
            File file1 = new File(p1);
            if (file1.exists()) {
                file1.delete();
            }
            FileUtils.writeByteArrayToFile(file1, imageData);
        } catch (Exception e) {
            logger.error("take screenshotXPC failed: " + e, udid);
        }

        Thread.sleep(200 * 1000);
    }


}
