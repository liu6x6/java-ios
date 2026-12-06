package com.xiao.ios.remote.services;


import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.UUID;

public class Openstdiosocket implements Closeable {
    public static final String ServerName = "com.apple.coredevice.openstdiosocket";

    private static final Logger logger = LoggerFactory.getLogger(Openstdiosocket.class);

    private String host;
    private int port ;
    private Socket socket;
    private boolean isRunning = false;
    private  InputStream inputStream;


    public Openstdiosocket(RsdDevice rsdDevice) throws IOException {
        this.host = rsdDevice.tunnelAddress;
        this.port =  rsdDevice.trustedRsd.getServicePort(ServerName);
        this.socket = com.xiao.ios.usbmuxd.DeviceEndpoints.connect(host, port);
        socket.setKeepAlive(true);
        this.inputStream = socket.getInputStream();

    }

    public UUID read() {
        try {
            byte[] buffer = new byte[16];
            int bytesRead = 0;
            while (bytesRead < 16) {
                int result = inputStream.read(buffer, bytesRead, 16 - bytesRead);
                if (result == -1) {
                    throw new RuntimeException("Failed to read 16 bytes from the socket.");
                }
                bytesRead += result;
            }

            ByteBuffer byteBuffer = ByteBuffer.wrap(buffer);
            long mostSigBits = byteBuffer.getLong();
            long leastSigBits = byteBuffer.getLong();
            return new UUID(mostSigBits, leastSigBits);
        } catch (Exception e) {
            throw new RuntimeException("Error while connecting to the socket or generating UUID", e);
        }
    }

    public void continueReadData() throws InterruptedException {
        isRunning = true;
            // Start a new thread for reading from the socket
          Thread thread =  new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                    String line;
                    while (isRunning && (line = reader.readLine()) != null) {
                       logger.info("Received: " + line);
                    }
                } catch (Exception e) {
                   logger.error("Error while reading from socket: " + e.getMessage());
                }
            });
          thread.start();
//          thread.join();  // could not have 2 thread join?

    }

    public void write(byte[] data) throws IOException {
        socket.getOutputStream().write(data);
    }


    public void close() throws IOException {
        inputStream.close();
        socket.close();
        isRunning = false;
    }

}
