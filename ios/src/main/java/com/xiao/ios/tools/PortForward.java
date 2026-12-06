package com.xiao.ios.tools;

import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.*;
import java.util.ArrayList;
import java.util.List;

public class PortForward {
    private static final Logger logger = LoggerFactory.getLogger(PortForward.class);

    private final String deviceUDID;
    private final int localPort;
    private final int devicePort;
    private ServerSocket serverSocket;
    private boolean started = false;
    private PortForwardUnit myUnit = null;

    private final List<CloseableAssetGarage> garages = new ArrayList<>();

    public PortForward(String deviceUDID, int localPort, int devicePort) {
        this.deviceUDID = deviceUDID;
        this.localPort = localPort;
        this.devicePort = devicePort;
    }


    public void start(PortForwardUnit unit) {
        logger.info("Creating new port forward task {} <-> {} on device {}", localPort, devicePort, deviceUDID);
        try {
            serverSocket = new ServerSocket(localPort, 0, InetAddress.getByName("127.0.0.1"));
            serverSocket.setReuseAddress(true);
            started = true;
        } catch (IOException e) {
            logger.debug("Exception for PortForward on local port {}", localPort, e);
            stop();
        }

        Thread portForwardThread = new Thread(() -> {
            Thread.currentThread().setName("LibJava-StartPortForward-" + deviceUDID);
            try {
                while (started) {
                    Socket socket = serverSocket.accept();
                    if (socket != null) {
                        CloseableAssetGarage garage = new CloseableAssetGarage();
                        garages.add(garage);
                        try {
                            garage.add(socket);
                            MuxdDeviceInfos device = IosDeviceManager.shareInstance().getDevice(deviceUDID);
                            MuxdClient client = MuxdDeviceClientFactory.create(deviceUDID, "PortForward-" + devicePort);
                            Stream clientStream = garage.add(client).getUsbmuxdStream();
                            if (client.connect(device.getDeviceID(), devicePort)) {
                                InputStream socketInputStream = garage.add(socket.getInputStream());
                                OutputStream clientOutputStream = garage.add(clientStream.getOutputStream());
                                InputStream clientInputStream = garage.add(clientStream.getInputStream());
                                OutputStream socketOutputStream = garage.add(socket.getOutputStream());
                                IosDeviceManager.executorService.submit(new StreamHandler(socketInputStream, clientOutputStream, garage));
                                IosDeviceManager.executorService.submit(new StreamHandler(clientInputStream, socketOutputStream, garage));
                            } else {
                                logger.warn("Failed to connect to device port {}", devicePort);
                            }
                        } catch (Exception ex) {
                            started = false;
                        }
                    }
                }
            } catch (IOException e) {
                logger.debug("Exception for PortForward on local port {}", localPort, e);
            }
            stop();
        });

        unit.setThreadHandler(portForwardThread);
        portForwardThread.start();
        this.myUnit = unit;

        while (started && !serverSocket.isBound()) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void stop() {
        if(started) {
            logger.info("Closing port forward task {} <-> {} on device {}", localPort, devicePort, deviceUDID);
            started = false;
            try {
                if (serverSocket != null) {
                    serverSocket.close();
                    serverSocket = null;
                }
            } catch (IOException e) {
                logger.debug("Exception when closing server socket", e);
            }

            for (CloseableAssetGarage garage : garages) {
                garage.closeAllAssets();
            }
            garages.clear();
        }
    }

    public void restart() {
        stop();
        start(myUnit);
    }

    private record StreamHandler(InputStream inputStream, OutputStream outputStream, CloseableAssetGarage garage) implements Runnable {
        @Override
            public void run() {
                try {
                    Thread.currentThread().setName("LibJava-StartPortForward-IO");
                    inputStream.transferTo(outputStream);
                } catch (IOException e) { // ignore
                } finally {
                    garage.closeAllAssets();
                }
            }
        }
}
