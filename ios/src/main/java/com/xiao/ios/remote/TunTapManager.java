package com.xiao.ios.remote;

import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TunTapManager {

    private static final Logger logger = LoggerFactory.getLogger(TunTapManager.class);
    private static final String TUN_DEVICE_SERVICE_ADDRESS = "127.0.0.1";
    static final int TUN_DEVICE_SERVICE_PORT = 58784;
    public final String address;
    public final int mtu;
    private Socket socket;
    private String deviceUDID;
    private final ExecutorService executorService = Executors.newFixedThreadPool(2);
    

    public TunTapManager(String address, int mtu,String deviceUDID) {
        this.address = address;
        this.mtu = mtu;
        this.deviceUDID = deviceUDID;
    }

    public void open(TunTapInterface connection) throws IOException {
        this.socket = new Socket(TUN_DEVICE_SERVICE_ADDRESS, TUN_DEVICE_SERVICE_PORT);
        Map<String, String> parameters = new HashMap<>();
        parameters.put("Command", "Create");
        parameters.put("Address", address);
        parameters.put("deviceUDID",deviceUDID);
        Gson gson = new Gson();
        String jsonString = gson.toJson(parameters);
        byte[] bytes = jsonString.getBytes(StandardCharsets.UTF_8);
        this.socket.getOutputStream().write(bytes);
        this.socket.getOutputStream().flush();
        this.executorService.submit(() -> {
            try {
                socket.getInputStream().transferTo(connection.getOutputStream());
            } catch (IOException e) {
                Thread.currentThread().interrupt();
            }
        });
        this.executorService.submit(() -> {
            try {
                connection.getInputStream().transferTo(socket.getOutputStream());
            } catch (IOException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    public void close() {
        try {
            this.socket.close();
        } catch (IOException e) { // ignore
        }

        // We need to destroy remoted tun device connection.
        try (Socket destroySocket = new Socket(TUN_DEVICE_SERVICE_ADDRESS, TUN_DEVICE_SERVICE_PORT)) {
            Map<String, String> parameters = new HashMap<>();
            parameters.put("Command", "Destroy");
            parameters.put("Address", address);
            parameters.put("deviceUDID",deviceUDID);
            Gson gson = new Gson();
            String jsonString = gson.toJson(parameters);
            byte[] bytes = jsonString.getBytes(StandardCharsets.UTF_8);
            destroySocket.getOutputStream().write(bytes);
            destroySocket.getOutputStream().flush();
        } catch (IOException e) {
            logger.error("Failed to destroy remote tun device on {}", address);
        }
    }

    public void write(byte[] data) throws IOException {
        this.socket.getOutputStream().write(data);
        this.socket.getOutputStream().flush();
    }
}
