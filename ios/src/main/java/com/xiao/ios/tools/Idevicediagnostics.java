package com.xiao.ios.tools;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.lockdownService.diagnostics.DiagnosticsLockdownClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class Idevicediagnostics extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(Idevicediagnostics.class);

    private DiagnosticsLockdownClient diagnosticsClient;

    public Idevicediagnostics(String deviceUDID) {
        super(deviceUDID);
    }

    public void init() throws DeviceScreenLockException {
        prepareDevice();
        diagnosticsClient = DiagnosticsLockdownClient.create(device, muxdClient);
        addServiceClient(diagnosticsClient);
    }

    public void restartDevice() {
        diagnosticsClient.restart();
    }

    public void shutdownDevice() {
        diagnosticsClient.shutdown();
    }

    public void sleepDevice() {
        diagnosticsClient.sleep();
    }

    public NSDictionary allInfo() {
        return diagnosticsClient.mobilegestalt(null);
    }

    public Map<String, String> getScreenInfo() {
        NSDictionary screenInfo = diagnosticsClient.mobilegestalt(new String[]{"screen-dimensions"});
        Map<String, String> info = new HashMap<>();
        try {
            Map<String, NSObject> resultMap = screenInfo.getHashMap();
            NSDictionary screenDimensions = (NSDictionary)resultMap.get("screen-dimensions");
            info.put("width", screenDimensions.objectForKey("main-screen-width").toString());
            info.put("height", screenDimensions.objectForKey("main-screen-height").toString());
            info.put("scale", screenDimensions.objectForKey("main-screen-scale").toString());
        } catch (Exception e) {
            logger.error("Failed to get screen info", e);
        }
        return info;
    }

    public String getModelName() {
        NSDictionary dictionary = diagnosticsClient.mobilegestalt(new String[]{"marketing-name"});
        try {
            Map<String, NSObject> resultMap = dictionary.getHashMap();
            return resultMap.get("marketing-name").toString();
        } catch (Exception e) {
            logger.error("Failed to get model name", e);
        }
        return "";
    }

    public Map<String, Float> getBatteryInfo() {
        NSDictionary batteryInfo = diagnosticsClient.ioregentry(null, "IOPMPowerSource", null);
        Map<String, Float> info = new HashMap<>();
        try {
            info.put("remainingCapacity", Float.parseFloat(batteryInfo.objectForKey("CurrentCapacity").toString()));
            info.put("temperature", Float.parseFloat(batteryInfo.objectForKey("Temperature").toString()) / 100f);
        } catch (Exception e) {
            logger.error("Failed to get battery info", e);
        }
        return info;
    }
}
