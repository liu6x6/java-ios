package com.xiao.ios.remote;

import com.google.gson.Gson;
import com.xiao.ios.services.CoreDeviceTunnelService;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.apache.commons.lang.SystemUtils;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static com.xiao.ios.remote.TunTapManager.TUN_DEVICE_SERVICE_PORT;

public class Entrance {

    private Entrance() {}

    private static final Logger logger = LoggerFactory.getLogger("device");
    private static final Map<String, RsdDevice> deviceManager = RsdDeviceRegistry.devices();

    public static void addDevice(String deviceUDID, String targetInterface) throws IOException {
        logger.info("About to connect device {}", deviceUDID);
        synchronized (deviceManager) {
            if (deviceManager.containsKey(deviceUDID)) {
                logger.info("Device already exists: {}", deviceUDID);
                return;
            }
            browse(targetInterface);
        }
        init();
    }

    public static void addLockdownDevice(String deviceUDID) {
        logger.info("About to connect lockdown device {}", deviceUDID);
        synchronized (deviceManager) {
            if (deviceManager.containsKey(deviceUDID)) {
                logger.info("Lockdown device already exists: {}", deviceUDID);
                return;
            }
            RsdDevice rsdDevice = new RsdDevice("LockdownTunnel", deviceUDID);
            deviceManager.put(deviceUDID, rsdDevice);
            Entrance.startLockdownTunnel(rsdDevice);
        }
    }

    public static void removeDevice(String deviceUDID) {
        RsdDeviceRegistry.remove(deviceUDID);
    }

    public static Map<String, RsdDevice> getDeviceManager() {
        return deviceManager;
    }

    public static void updateDeviceManager(String deviceUDID, RsdDevice rsdDevice) {
        deviceManager.put(deviceUDID, rsdDevice);
    }

    public static boolean isEstablishedTunnel(String address) {
        for (Map.Entry<String, RsdDevice> entry : deviceManager.entrySet()) {
            RsdDevice rsdDevice = entry.getValue();
            if(rsdDevice.untrustedAddress.equals(address)) {
                if (rsdDevice.tunnelAddress != null) {
                    return true;
                }
                break;
            }
        }
        return false;
    }

    public static void browse(String targetInterface) throws IOException {
        List<String> addresses = Bonjour.getRemotedAddresses(targetInterface);
        logger.info("{} Totally {} remoted adapters found. They are: {}", targetInterface, addresses.size(), addresses);
        if (!addresses.isEmpty()) {
            Entrance.sendRemotedIfRequired("STOP");
            for (String address : addresses) {
                updateUntrustedDevice(address, true);
            }
            Entrance.sendRemotedIfRequired("CONT");
        } else {
            logger.info("{} No new remoted adapters found.", targetInterface);
            try {
                if(!targetInterface.isEmpty()) {
                    logger.info("sleep 5 seconds and try to browse for {} again.", targetInterface);
                    Thread.sleep(5000);
                    browse(targetInterface);
                }
            } catch (InterruptedException ex2) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static boolean updateUntrustedDevice(String address, boolean retry) {
        logger.info("Trying to update untrusted device on {}", address);
        if (isEstablishedTunnel(address)) {
            logger.info("already established tunnel: {}", address);
            return true;
        }
        try (RemoteServiceDiscoveryService remoteServiceDiscoveryService = new RemoteServiceDiscoveryService(address, 58783)) {
            remoteServiceDiscoveryService.connect();
            Version osVersion = new Version(remoteServiceDiscoveryService.getProductVersion());
            if (osVersion.getMajor() == 17 && osVersion.getMinor() < 4) {
                logger.info("This is a {} device, requesting TCP tunnel ......", osVersion);
                String deviceUDID = remoteServiceDiscoveryService.getDeviceUDID();
                int tunnelServicePort = remoteServiceDiscoveryService.getServicePort(CoreDeviceTunnelService.SERVICE_NAME);
                RsdDevice rsdDevice = new RsdDevice(address, deviceUDID);
                rsdDevice.tunnelServicePort = tunnelServicePort;
                updateDeviceManager(deviceUDID, rsdDevice);
            }
        } catch (NoRouteToHostException e) {
            logger.error("Not a valid address: {}", address);
            return false;
        } catch (IOException e) {
            if (retry) {
                logger.info("Retry to update untrusted device on {}", address);
                return updateUntrustedDevice(address, false);
            } else {
                logger.error("Failed to connect: {}", address, e);
                return false;
            }
        }
        return true;
    }

    public static void init() {
        Entrance.getDeviceManager().forEach((deviceUDID, rsdDevice) -> {
            if (rsdDevice.getRemoteTunnel() == null && rsdDevice.status == 0) {
                try {
                    Entrance.startTunnel(rsdDevice);
                } catch (Exception e) {
                    logger.error("Failed to startTunnel: {}", rsdDevice, e);
                    rsdDevice.destroyDevice();
                }
            }
        });
    }

    public static void startTunnel(RsdDevice device) {
        RemoteTunnel remoteTunnel = new RemoteTunnel(device);
        device.setRemoteTunnel(remoteTunnel);
        Thread thread = new Thread(remoteTunnel);
        thread.start();
    }

    public static void startLockdownTunnel(RsdDevice rsdDevice) {
        RemoteTunnel remoteTunnel = new RemoteTunnel(rsdDevice, true);
        rsdDevice.setRemoteTunnel(remoteTunnel);
        remoteTunnel.setUsingLockdown(true);
        new Thread(remoteTunnel).start();
    }

    public static void sendRemotedIfRequired(String command) throws IOException {
        if (SystemUtils.IS_OS_MAC && UserspaceTunnel.mode().equals("kernel")) {
            try (Socket socket = new Socket("127.0.0.1", TUN_DEVICE_SERVICE_PORT)) {
                Map<String, String> parameters = new HashMap<>();
                parameters.put("Command", command);
                String jsonString = new Gson().toJson(parameters);
                socket.getOutputStream().write(jsonString.getBytes(StandardCharsets.UTF_8));
                socket.getOutputStream().flush();
                String response = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                logger.info("{}", response);
            } catch (Exception e) {
                throw new IOException("Failed to connect to ios-tun-device tool!", e);
            }
        }
    }
}
