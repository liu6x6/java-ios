package com.xiao.ios.tools;


import com.xiao.ios.IosDeviceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class IosDeviceRefreshHelper {

    private static final Logger logger = LoggerFactory.getLogger(IosDeviceRefreshHelper.class);
    private static final Object deviceResolveLocker = new Object();

    private static IosDeviceRefreshHelper instance;

    public static IosDeviceRefreshHelper getInstance() {
        if(null == instance){
            instance = new IosDeviceRefreshHelper();
        }
        return instance;
    }



    private final ScheduledExecutorService refreshScheduler = Executors.newScheduledThreadPool(1);


    private boolean isStarted = false;

    public void start() {
        if (isStarted) {
            logger.info("[IOS] Scheduled task is running. Skipping ......");
            return;
        }
        isStarted = true;
        logger.info("[IOS] Starting a scheduled task to refresh device list every 30 sec ......");
        refreshScheduler.scheduleAtFixedRate(this::refreshDevices, 1, 30, TimeUnit.SECONDS);
        // set the DeviceMangerImpl conf path
    }

    public void stop() {
        refreshScheduler.shutdown();
        isStarted = false;
    }

    public void refreshDevices() {
        try {
            Map<Integer, String> map =  IosDeviceManager.shareInstance().listDevice();
            for (String id : map.values()) {
                logger.info("refreshDevices {}",map.values());
            }

        } catch (Exception ex) {
            logger.error("Failed to get connected devices. ", ex);
        }
    }
//
//    private List<IosDeviceImpl> createDevices(List<String> l) {
//        List<IosDeviceImpl> res = new ArrayList<>();
//
//        for(String deviceUDID : l) {
//            res.add(IosDeviceImpl.from(deviceUDID, deviceIsConnectedHandler));
//        }
//
//        return res;
//    }



//    private void resolveChanges(Collection<String> previous, Collection<String> current) {
//        synchronized (deviceResolveLocker) {
//            List<String> toBeRemoved = difference(previous, current);
//            List<String> toBeConnected = difference(current, previous);
//
//            for (String deviceUDID : toBeRemoved) {
//                deviceLogger.info("{} [iOS] device has been DISCONNECTED", deviceUDID);
//                Device device = IosCommonDeviceHelper.getInstance().getDeviceWithoutException(deviceUDID);
//                if (null != device) {
//                    IosCommonDeviceHelper.getInstance().removeDevice(deviceUDID);
//                    sendNotificationForChange(device, false);
//                }
//            }
//
//            for (String deviceUDID : toBeConnected) {
//                deviceLogger.info("{} [iOS] device is CONNECTED", deviceUDID);
//                IosDeviceImpl device = IosDeviceImpl.from(deviceUDID, deviceIsConnectedHandler);
//                boolean isSucceeded = IosCommonDeviceHelper.getInstance().addDevice(device);
//                if (isSucceeded) {
//                    device.setup();
//                    sendNotificationForChange(device,true);
//                } else{
//                    deviceLogger.info("{} [iOS] device is already CONNECTED, ignore it", deviceUDID);
//                }
//            }
//        }
//    }

    private List<String> difference(Collection<String> a, Collection<String> b) {
        List<String> result = new ArrayList<>(a);
        result.removeAll(b);
        return result;
    }
}
