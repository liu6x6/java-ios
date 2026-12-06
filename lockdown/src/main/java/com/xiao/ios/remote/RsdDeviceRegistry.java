package com.xiao.ios.remote;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RsdDeviceRegistry {
    private static final Logger logger = LoggerFactory.getLogger("device");
    private static final Map<String, RsdDevice> devices = new ConcurrentHashMap<>();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                devices.values().forEach(RsdDevice::destroyDevice), "ios-tunnel-cleanup"));
    }

    private RsdDeviceRegistry() {}

    public static Map<String, RsdDevice> devices() {
        return devices;
    }

    public static void remove(String deviceUDID) {
        logger.info("About to remove RSD device {}", deviceUDID);
        synchronized (devices) {
            RsdDevice device = devices.get(deviceUDID);
            if (device == null) {
                logger.info("RSD Device does not exist: {}", deviceUDID);
                return;
            }
            device.destroyDevice();
            devices.remove(deviceUDID);
        }
    }
}
