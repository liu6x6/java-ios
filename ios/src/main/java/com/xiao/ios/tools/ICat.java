package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class ICat extends BaseDeviceTool {
    private static final Logger logger = LoggerFactory.getLogger(ICat.class);

    public ICat(String deviceUDID) {
        super(deviceUDID);
    }

    public void runServer(int devicePort) {
        prepareDevice();
        boolean result = muxdClient.connect(device.getDeviceID(), devicePort);
        if (!result) {
            logger.error("Could not start iCat for device = {} port = {}", device.getUDID(), devicePort);
        }

        final InputStream clientFrom = System.in;
        final OutputStream clientTo = System.out;

        new Thread(() -> {
            try (OutputStream deviceTo = muxdClient.getUsbmuxdStream().getOutputStream()) {
                clientFrom.transferTo(deviceTo);
            } catch (IOException e) {
                logger.error("Count not create pine from client to device");
            }
        }).start();

        new Thread(() -> {
            try (InputStream deviceFrom = muxdClient.getUsbmuxdStream().getInputStream()) {
                deviceFrom.transferTo(clientTo);
            } catch (IOException e) {
                logger.error("Count not create pine from device to client");
            }
        }).start();
    }
}
