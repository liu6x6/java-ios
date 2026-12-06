package com.xiao.ios.tools;


import com.xiao.ios.IosDeviceEventListener;
import com.xiao.ios.usbmuxd.muxdMessage.DeviceMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class IosDeviceEventListenerService {
    private static final Logger logger = LoggerFactory.getLogger(IosDeviceEventListenerService.class);
    private static Map<Integer, String> connectedDevices = new HashMap<>();
    private static final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private static IdeviceListener ideviceListener = null;
    private static final IosDeviceEventListener iosDeviceEventListener = new IosDeviceEventListener() {
        @Override
        public void deviceConnected(DeviceMessage message) {
            connectedDevices.put(message.getDeviceId(), message.getDeviceUDID());
            logger.info("{} [iOS] Device connected! [{}]", message.getDeviceUDID(), message.getDeviceId());
            refreshDevices();
        }

        @Override
        public void deviceDisconnected(DeviceMessage message) {
            String deviceUDID = connectedDevices.get(message.getDeviceId());
            connectedDevices.remove(message.getDeviceId());
            logger.info("{} [iOS] Device disconnected! [{}]", deviceUDID, message.getDeviceId());
            refreshDevices();
        }

        @Override
        public void devicePaired(DeviceMessage message) {
            String deviceUDID = connectedDevices.get(message.getDeviceId());
            logger.info("{} [iOS] Device Paired! [{}]", deviceUDID, message.getDeviceId());
//            IosCommonDeviceHelper.getInstance().removeDevice(deviceUDID);
            refreshDevices();
        }
    };

    private static void refreshDevices() {
        logger.info("refreshDevices");
        IosDeviceRefreshHelper.getInstance().refreshDevices();
    }

    private static void initThread() {
        logger.info("Init device listener thread!");
        executorService.submit(() -> {
            ideviceListener = new IdeviceListener();
            ideviceListener.registerListener(iosDeviceEventListener);
            ideviceListener.startDeviceListen();
        });
    }

    public static List<String> getConnectedDevices() {
        connectedDevices = (new ListDevices()).getDeviceMap();
        if (ideviceListener == null) {
            try {
                initThread();
            } catch (Exception e) { // ignore for testing
            }
        }
        return new ArrayList<>(connectedDevices.values());
    }
}