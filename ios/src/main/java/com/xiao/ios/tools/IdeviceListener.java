package com.xiao.ios.tools;

import com.xiao.ios.IosDeviceEventListener;
import com.xiao.ios.usbmuxd.DeviceListener;
import com.xiao.ios.usbmuxd.muxdMessage.MessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class IdeviceListener {
    private static final Logger logger = LoggerFactory.getLogger(IdeviceListener.class);
    private IosDeviceEventListener deviceEventListener;
    private String listenerUid = null;
    private DeviceListener deviceListener;

    public void registerListener(IosDeviceEventListener listener) {
        this.deviceEventListener = listener;
    }

    public void unRegisterListener() {
        this.deviceEventListener = null;
    }

    public void startDeviceListen() {
        deviceListener = new DeviceListener();
        deviceListener.start();
        listenerUid = deviceListener.register(message -> {
            if (message.messageType == MessageType.ATTACHED) {
                logger.debug("get an Attached Message device = {} - {}", message.getDeviceId(), message.getDeviceUDID());
                if (deviceEventListener != null) {
                    deviceEventListener.deviceConnected(message);
                }
            }
            if (message.messageType == MessageType.PAIRED){
                logger.debug("get a Paired Message device = {} ",message.getDeviceUDID());
                if (deviceEventListener != null) {
                    deviceEventListener.devicePaired(message);
                }
            }
            if (message.messageType == MessageType.DETACHED) {
                logger.debug("get a Detached Message device = {}", message.getDeviceId());
                if (deviceEventListener != null) {
                    deviceEventListener.deviceDisconnected(message);
                }
            }
        });
        deviceListener.run();
    }

    public void stopDeviceListen() {
        if (listenerUid != null) {
            deviceListener.unregister(listenerUid);
            deviceListener.stop();
        }
    }
}
