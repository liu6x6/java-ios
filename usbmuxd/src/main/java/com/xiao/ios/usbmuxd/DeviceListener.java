package com.xiao.ios.usbmuxd;

import com.xiao.ios.usbmuxd.muxdMessage.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class DeviceListener implements Runnable {

    private MuxdClient muxdClient;

    private boolean running = false;

    private final Map<String, Consumer<DeviceMessage>> consumers = Collections.synchronizedMap(new HashMap<>());

    private static final Logger logger = LoggerFactory.getLogger(DeviceListener.class);

    public DeviceListener() {
        this.muxdClient = MuxdDeviceClientFactory.create("N/A", "DeviceListener");
    }

    public String register(Consumer<DeviceMessage> deviceListener) {
        String uid = UUID.randomUUID().toString();
        consumers.put(uid, deviceListener);
        return uid;
    }

    public void unregister(String uid) {
        consumers.remove(uid);
    }

    public void start() {
        running = true;
        Message listenMessage = new ListenMessage();
        // write the data
        muxdClient.writeMuxMessage(listenMessage, 1);

        ResultMessage resultMessage = muxdClient.readMuxMessage(ResultMessage.class);
        logger.info("readMessage = " + resultMessage.toString());
    }

    @Override
    public void run() {
        while (running) {
            DeviceMessage message = muxdClient.readMuxMessage(DeviceMessage.class);
            if (message.messageType == MessageType.ATTACHED) {
                logger.info("get an Attached Message");
            }
            if (message.messageType == MessageType.PAIRED){
                logger.info("get a Paired Message");
            }
            if (message.messageType == MessageType.DETACHED) {
                logger.info("get a Detached Message");
            }
            notify(message);
        }
    }

    private void notify(DeviceMessage deviceMsg) {
        synchronized (consumers) {
            consumers.values().forEach(c -> c.accept(deviceMsg));
        }
    }

    public void stop() {
        if (muxdClient!=null) {
            try {
                muxdClient.close();
            } catch (IOException e) {
                logger.error("DeviceListener close", e);
            }
        }
    }
}
