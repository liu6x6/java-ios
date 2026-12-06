package com.xiao.ios17.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.concurrent.atomic.AtomicInteger;

public class TunDeviceServerSocket {

    private static final Logger logger = LoggerFactory.getLogger(TunDeviceServerSocket.class);
    private static final ExecutorService executorService = Executors.newCachedThreadPool();

    private ServerSocket serverSocket;
    public static final int TUN_DEVICE_SERVICE_PORT = 58784;
    private static final int TUN_DEVICE_SERVICE_MTU = 16000;
    private boolean running = true;
    private AtomicInteger uTunId = new AtomicInteger(20);
    private static final String ADDRESS = "Address";
    private static final String DEVICE_UUID = "deviceUDID";

    private static final Gson mGson = new Gson();

    private final ConcurrentHashMap<String, DeviceProxy> proxyMap = new ConcurrentHashMap<>();

    private TunDeviceServerMonitor monitor;

    public TunDeviceServerSocket() throws IOException {
        this.serverSocket = new ServerSocket(TUN_DEVICE_SERVICE_PORT, 0, InetAddress.getByName("127.0.0.1"));
        this.monitor = new TunDeviceServerMonitor(this);
    }

    public boolean isRunning() {
        return running;
    }

    public ServerSocket getServerSocket() {
        return serverSocket;
    }

    public void start() throws IOException {
        String localAddress = InetAddress.getLocalHost().getHostAddress();
        logger.info("Starting tun device server on {}", localAddress);
        monitor.startMonitoring();
        while (this.running) {
            Socket socket = serverSocket.accept();
            logger.info("get a new connection");
            executorService.submit(() -> {
                try {
                    initTunnel(socket);
                } catch (IOException e) {
                    logger.error("initTunnel failed:", e);
                    try {
                        socket.close();
                    } catch (IOException ex) {
                        logger.error("close socket failed:", ex);
                    }
                }
            });
        }
        close();
    }

    public void close() throws IOException {
        this.running = false;
        this.serverSocket.close();
    }

    private void initTunnel(Socket socket) throws IOException {
        byte[] bytes = new byte[1024];
        int length;
        if ((length = socket.getInputStream().read(bytes)) != -1) {
            String jsonString = new String(bytes, 0, length);
            logger.info("***** Rx message: {}", jsonString);
            JsonObject json = trimAndGetJson(jsonString);

            String command = json.get("Command").getAsString();
            switch (command) {
                case "STOP":
                    socket.getOutputStream().write(RemotedHandler.stopRemotedIfRequired().getBytes(StandardCharsets.UTF_8));
                    socket.getOutputStream().flush();
                    socket.close();
                    break;
                case "CONT":
                    socket.getOutputStream().write(RemotedHandler.contRemotedIfRequired().getBytes(StandardCharsets.UTF_8));
                    socket.getOutputStream().flush();
                    socket.close();
                    break;
                case "Create":
                    createReadTasks(socket, json);
                    break;
                case "Destroy":
                    destroyReadTasks(json);
                    socket.close();
                    break;
                case "FetchInterface":
                    socket.getOutputStream().write(fetchInterfaceName(json).getBytes(StandardCharsets.UTF_8));
                    socket.getOutputStream().flush();
                    socket.close();
                    break;
                case "Restart":
                    restartService();
                    socket.close();
                    break;
                case "log":
                    startLogStream(socket);
                    socket.close();
                    break;
                default:
                    socket.close();
                    break;
            }
        } else {
            socket.close();
        }
    }


    private void startLogStream(Socket socket) { // start to capture log
    }

    private void restartService() throws IOException {
        logger.info("will restart the whole server");
        this.serverSocket.close();
        this.serverSocket = new ServerSocket(TUN_DEVICE_SERVICE_PORT, 0, InetAddress.getByName("127.0.0.1"));
        start();

    }

    public JsonObject trimAndGetJson(String jsonString) throws IOException {
        JsonObject json;
        try {
            json = mGson.fromJson(jsonString, JsonObject.class);
        } catch (Exception e) {
            int start = jsonString.indexOf("{");
            int end = jsonString.indexOf("}");
            logger.error("Start = {}, end = {}", start, end);
            try {
                jsonString = jsonString.substring(0, end + 1);
                logger.info("try to parse the string {}", jsonString);
                json = mGson.fromJson(jsonString, JsonObject.class);
            } catch (Exception e1) {
                throw new IOException("Failed to parse JSON data", e1);
            }
        }
        return json;
    }

    private void createReadTasks(Socket socket, JsonObject json) throws IOException {
        String address;
        String deviceUDID;
        try {
            address = json.get(ADDRESS).getAsString();
            deviceUDID =  json.get(DEVICE_UUID).getAsString();

        } catch (NullPointerException e){
            logger.error("there is no Address or deviceUDID from JSON");
            socket.close();
            return;
        }

        int id = uTunId.getAndIncrement();
        String name = "utun" + id;
        DeviceProxy tunDevice = new DeviceProxy(id, name, TUN_DEVICE_SERVICE_MTU, address);
        tunDevice.setDeviceUUID(deviceUDID);
        tunDevice.setSocket(socket);
        tunDevice.config();

        // 原子更新 proxyMap
        proxyMap.compute(deviceUDID, (key, tunDeviceOld) -> {
            if (tunDeviceOld != null) {
                try {
                    tunDeviceOld.close();
                } catch (Exception e) {//ignore
                }
            }
            return tunDevice;
        });

        tunDevice.threadRunning = true;
        executorService.submit(new SocketReadTaskHandler(tunDevice, socket,deviceUDID));
        executorService.submit(new SocketWriteTaskHandler(tunDevice, socket,deviceUDID));
    }

    private void destroyReadTasks(JsonObject jsonObject) throws IOException {
        String deviceUDID =  jsonObject.get(DEVICE_UUID).getAsString();
        DeviceProxy tunDevice = proxyMap.get(deviceUDID);
        if (tunDevice != null) {
            tunDevice.close();
            proxyMap.remove(deviceUDID);
        }
    }

    private String fetchInterfaceName(JsonObject jsonObject) {
        String deviceUDID =  jsonObject.get(DEVICE_UUID).getAsString();
        DeviceProxy tunDevice = proxyMap.get(deviceUDID);
        if (tunDevice != null) {
            return tunDevice.getName();
        }
        return "";
    }

    static byte[] readIPv6Packet(InputStream input) throws IOException {
        byte[] header = input.readNBytes(40);
        if (header.length == 0) {
            return null;
        }
        if (header.length != 40) {
            throw new EOFException("Incomplete IPv6 header: " + header.length + "/40 bytes");
        }
        int version = Byte.toUnsignedInt(header[0]) >> 4;
        if (version != 6) {
            throw new IOException("Expected IPv6 packet, got IP version " + version);
        }
        int payloadLength = Short.toUnsignedInt(ByteBuffer.wrap(header, 4, 2).getShort());
        byte[] packet = Arrays.copyOf(header, header.length + payloadLength);
        int received = input.readNBytes(packet, header.length, payloadLength);
        if (received != payloadLength) {
            throw new EOFException("Incomplete IPv6 payload: " + received + "/" + payloadLength + " bytes");
        }
        return packet;
    }

    private record SocketReadTaskHandler(DeviceProxy tunDevice, Socket socket, String deviceUDID) implements Runnable {
        @Override
        public void run() {
            logger.info("will start read task for device {}",deviceUDID);
            Thread.currentThread().setName("TunDevice-Write-" + deviceUDID);
            while (socket.isConnected() && tunDevice.threadRunning) {
                try {
                    byte[] packet = readIPv6Packet(socket.getInputStream());
                    if (packet == null) {
                        break;
                    }
                    tunDevice.write(packet);
                } catch (IOException e) {
                    if (tunDevice.threadRunning) {
                        logger.error("Device-to-utun forwarding failed for device {}", deviceUDID, e);
                    }
                    tunDevice.threadRunning = false;
                }
            }
            tunDevice.threadRunning = false;
            try {
                logger.info("will stop read task for device {}",deviceUDID);
                socket.close();
            } catch (IOException ex) { // ignore
            }
        }
    }

    private record SocketWriteTaskHandler(DeviceProxy tunDevice, Socket socket, String deviceUDID) implements Runnable {
        @Override
        public void run() {
            logger.info("will start write task for device {}",deviceUDID);
            Thread.currentThread().setName("TunDevice-Read-" + deviceUDID);
            while (socket.isConnected() && tunDevice.threadRunning) {
                try {
                    byte[] packetBytes = tunDevice.read();

                    if (packetBytes != null && packetBytes.length > 0) {
                        socket.getOutputStream().write(packetBytes);
                        socket.getOutputStream().flush();
                    }
                } catch (IOException e) {
                    if (tunDevice.threadRunning) {
                        logger.error("Utun-to-device forwarding failed for device {}", deviceUDID, e);
                    }
                    tunDevice.threadRunning = false;
                }
            }
            try {
                logger.info("will stop write task for device {}",deviceUDID);
                socket.close();
            } catch (IOException ex) { // ignore
            }
        }
    }

    public static List<String> activeInterfaceNames() {
        List<String> interfaceNames = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface netInterface : Collections.list(interfaces)) {
                interfaceNames.add(netInterface.getName());
            }
        } catch (Exception e) {
            logger.error("get active interface name failed:", e);
        }
        return interfaceNames;
    }
}
