package com.xiao.ios.lockdown.lockdownService.rebootWaiter;

import com.xiao.ios.usbmuxd.DeviceListener;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.muxdMessage.MessageType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RebootWaiter {

    private static final Logger logger = LoggerFactory.getLogger(RebootWaiter.class);

    private boolean isDeviceAttached = false;
    private DeviceListener deviceListener;
    private String listenerUDID;

    public RebootWaiter(MuxdDeviceInfos device, boolean shouldPair) {
        logger.info("Creating client on {} with shouldPair = {}", device, shouldPair);
        MuxdClient muxdClient = MuxdDeviceClientFactory.create();
        logger.info("Created client {}", muxdClient);
    }

    public void listenMessage() {
        deviceListener = new DeviceListener();
        deviceListener.start();
        listenerUDID = deviceListener.register(message -> {
            if (message.messageType == MessageType.ATTACHED) {
                logger.info("get an Attached Message device = {}", message.getDeviceUDID());
                isDeviceAttached = true;
            }
            if (message.messageType == MessageType.PAIRED) {
                logger.info("get a Paired Message device = {}", message.getDeviceUDID());

            }
            if (message.messageType == MessageType.DETACHED) {
                logger.info("get a Detached Message device = {}", message.getDeviceUDID());
            }
        });
        deviceListener.run();
    }

    public static RebootWaiter create(MuxdDeviceInfos device, boolean shouldPair) {
        return new RebootWaiter(device, shouldPair);
    }

    public void waitForReboot() {
        isDeviceAttached = false;
        Thread thread = new Thread("Device Attached Thread") {
            @Override
            public void run() {
                listenMessage();
            }
        };
        thread.start();

        while (!isDeviceAttached) {
            logger.info("device is reconnected");
            deviceListener.unregister(listenerUDID);
            deviceListener.stop();
            isDeviceAttached = true;
            thread.interrupt();
        }
    }
}
