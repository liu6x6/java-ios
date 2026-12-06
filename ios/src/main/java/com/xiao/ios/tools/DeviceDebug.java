package com.xiao.ios.tools;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.debug.DebugLockdownClient;
import com.xiao.ios.lockdown.lockdownService.debug.DebugServerClient;
import com.xiao.ios.lockdown.lockdownService.debug.DebugServerException;
import com.xiao.ios.lockdown.lockdownService.installation.InstallationProxyLockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.*;
import java.util.Arrays;

public class DeviceDebug extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(DeviceDebug.class);
    private static final String SERVER_NAME_17 = "com.apple.internal.dt.remote.debugproxy";
    private DebugLockdownClient client;
    private boolean useRsd;

    private static final int DEFAULT_RECEIVE_TIMEOUT = 5 * 1000;


    private InstallationProxyLockdownClient installationProxyLockdownClient;

    public DeviceDebug(String deviceUDID) throws DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        installationProxyLockdownClient = InstallationProxyLockdownClient.create(device,muxdClient);
    }

    public DeviceDebug(RsdDevice rsdDevice) throws DeviceScreenLockException {
        super(rsdDevice);
        this.useRsd = true;
        prepareDevice();
        installationProxyLockdownClient = InstallationProxyLockdownClient.create(device,muxdClient);

    }


    // for iOS17+
    public void startDebugServer() throws IOException {
       int port = rsdDevice.trustedRsd.getServicePort(SERVER_NAME_17);
       var host = rsdDevice.trustedRsd.address;

       logger.info("========================");
       logger.info("debug server port is at connect://[{}]:{}",host,port);

    }

    // for iOS17+ debug
    public void startDebugServerDebug() throws IOException, InterruptedException {
        int port = rsdDevice.trustedRsd.getServicePort(SERVER_NAME_17);
        var host = rsdDevice.trustedRsd.address;


        logger.info("========================");
        logger.info("debug server port is at \n process connect connect://[{}]:{}",host,port);
        int portL = 12346;

        Socket socket = com.xiao.ios.usbmuxd.DeviceEndpoints.connect(host, port);
        socket.setSoTimeout(0);
        socket.setKeepAlive(true);

        outputStream = socket.getOutputStream();
        inputStream = socket.getInputStream();

        startTCPServer17(portL);

    }

    // for iOS16-
    public void startDebugServer(int port) throws IOException, DeviceScreenLockException, InterruptedException {
//        prepareLockdown();
        client = DebugLockdownClient.create(device,muxdClient);
        addServiceClient(client);

        startTCPServer(port);
    }

    public void run17(String bundleId) throws IOException, LockdownException, DebugServerException {
        NSDictionary dict = getPath(bundleId);
        NSDictionary pathDict = (NSDictionary) dict.get(bundleId);

        logger.info("pathDict = {}",pathDict);

        String container = pathDict.get("Container").toString();
        String execute = pathDict.get("CFBundleExecutable").toString();
        String path = pathDict.get("Path").toString();

        logger.info("App {} container = {}",bundleId,container);
        logger.info("App {} path = {}",bundleId,path);
        logger.info("App {} execute = {}",bundleId,execute);

        // For iOS 17+ need socket
        int port = rsdDevice.trustedRsd.getServicePort(SERVER_NAME_17);
        var host = rsdDevice.trustedRsd.address;

        logger.info("========================");
        logger.info("debug server proxy port is at connect://[{}]:{}",host,port);

        Socket socket = com.xiao.ios.usbmuxd.DeviceEndpoints.connect(host, port);
        socket.setSoTimeout(DEFAULT_RECEIVE_TIMEOUT);
        socket.setKeepAlive(true);


        outputStream = socket.getOutputStream();
        inputStream = socket.getInputStream();

        DebugServerClient debugServerClient = new DebugServerClient(inputStream,outputStream);
        // for iOS17 only need path
        debugServerClient.setWorkingDir(path);
        debugServerClient.setAppPath(path);

        debugServerClient.sendCommandsFlow17();

        debugServerClient.keepReceiving();

    }

    public void run(String bundleId) throws IOException, LockdownException, DeviceScreenLockException, DebugServerException {
        NSDictionary dict = getPath(bundleId);
        NSDictionary pathDict = (NSDictionary) dict.get(bundleId);

        logger.info("pathDict = {}",pathDict);

        String container = pathDict.get("Container").toString();
        String execute = pathDict.get("CFBundleExecutable").toString();
        String path = pathDict.get("Path").toString();

        logger.info("App {} container = {}",bundleId,container);
        logger.info("App {} path = {}",bundleId,path);
        logger.info("App {} execute = {}",bundleId,execute);

        // <= iOS17 still old way
        MuxdClient muxdClient1 = MuxdDeviceClientFactory.create(device.getUDID(), this.getClass().getSimpleName());
        client = DebugLockdownClient.create(device, muxdClient1);
        addServiceClient(client);

        outputStream = client.getLockdownStream().getRawStream().getOutputStream();
        inputStream = client.getLockdownStream().getRawStream().getInputStream();

        DebugServerClient debugServerClient = new DebugServerClient(inputStream,outputStream);
        debugServerClient.setWorkingDir(container);
        debugServerClient.setAppPath(path + "/" + execute);

        debugServerClient.sendCommandsFlow();


       debugServerClient.keepReceiving();

    }


    private NSDictionary getPath(String bundleId) throws IOException, LockdownException {
        return installationProxyLockdownClient.getAppPath(bundleId);
    }

    private NSDictionary getContainer(String bundleId) throws IOException, LockdownException {
       return installationProxyLockdownClient.getAppPath(bundleId);
    }


    private ServerSocket serverSocket;
    private boolean started = false;
    private OutputStream outputStream;
    private InputStream inputStream;

    private void startTCPServer(int port) throws IOException, InterruptedException {
        serverSocket = new ServerSocket(port, 0, InetAddress.getByName("127.0.0.1"));
        serverSocket.setReuseAddress(true);
        started = true;
        outputStream = client.getLockdownStream().getRawStream().getOutputStream();
        inputStream = client.getLockdownStream().getRawStream().getInputStream();

        Thread portForwardThread = new Thread(() -> {
            Thread.currentThread().setName("LibJava-StartPortDebug-" + deviceUDID);
            try {
                while (started) {
                    Socket socket = serverSocket.accept();
                    startHandleSocket(socket);

                }
            } catch (IOException e) {
                logger.error("failed to launch the TCP server");
            }
        });
        portForwardThread.start();
        portForwardThread.join();

    }

    public void startHandleSocket(Socket socket) throws IOException {
        logger.info("get a socket connected");
        startWriteThread(socket);
        startReadThread(socket);

    }

    private void startReadThread(Socket socket) throws IOException {
        InputStream socketIn = socket.getInputStream();

        Thread read = new Thread(() -> {
            Thread.currentThread().setName("LibJava-debug-socket-write-" + deviceUDID);

            byte[] buffer = new byte[1024];
            int bytesRead;

            // Read from socket and print to System.out
            try {
                while ((bytesRead = socketIn.read(buffer)) != -1) {
                    byte[] actualData = Arrays.copyOf(buffer, bytesRead);

                    logger.info("===========>> read {} bytes data from Socket \n{}",bytesRead, HexDump.hexDump2(actualData).trim());
                    client.getLockdownStream().writeBytes(actualData);

//                    outputStream.write(buffer);
//                    outputStream.flush();
                }
            } catch (IOException e) {
                logger.error("failed to handle the read thread",e);

            }

        });
        read.start();
    }

    private void startWriteThread(Socket socket) throws IOException {
        OutputStream socketOut = socket.getOutputStream();

        Thread write = new Thread(() -> {
            Thread.currentThread().setName("LibJava-debug-socket-read-" + deviceUDID);

            byte[] buffer = new byte[1024];
            int bytesRead;

            try {
                while ((bytesRead = client.getLockdownStream().readBytes(buffer)) != -1) {
                    byte[] actualData = Arrays.copyOf(buffer, bytesRead);

                    logger.info("<<=========== read {} bytes data from device \n{}", bytesRead,HexDump.hexDump2(actualData).trim());

                    socketOut.write(actualData);
                    socketOut.flush();

                }
            } catch (IOException e) {
                logger.error("failed to handle the write thread",e);
            }

        });
        write.start();
    }


    // ===== for test code
    private void startTCPServer17(int port) throws IOException, InterruptedException {
        logger.info("will start at :{}",port);
        logger.info("will start proxy at \n process connect connect://[::1]:{}",port);

        ServerSocket serverSocket = new ServerSocket();

        // Set to use IPv6 explicitly
        InetAddress ipv6Address = InetAddress.getByName("::1");
        serverSocket.bind(new InetSocketAddress(ipv6Address, port));

        serverSocket.setReuseAddress(true);
        started = true;

        Thread portForwardThread = new Thread(() -> {
            Thread.currentThread().setName("LibJava-StartPortDebug17-" + deviceUDID);
            try {
                while (started) {
                    Socket socket = serverSocket.accept();
                    startHandleSocket17(socket);

                }
            } catch (IOException e) {
                logger.error("failed to launch the TCP server");
            }
        });
        portForwardThread.start();
        portForwardThread.join();
    }

    public void startHandleSocket17(Socket socket) throws IOException {
        logger.info("get a socket connected for iOS17");

        startWriteThread17(socket);
        startReadThread17(socket);
    }

    private void startReadThread17(Socket socket) throws IOException {
        InputStream socketIn = socket.getInputStream();

        Thread read = new Thread(() -> {
            Thread.currentThread().setName("LibJava-debug-socket-write-" + deviceUDID);

            byte[] buffer = new byte[1024];
            int bytesRead;

            // Read from socket and print to System.out
            try {
                while ((bytesRead = socketIn.read(buffer)) != -1) {
                    byte[] actualData = Arrays.copyOf(buffer, bytesRead);
                    logger.info("===========>> read {} bytes data from Socket \n{}",bytesRead, HexDump.hexDump2(actualData).trim());

                    outputStream.write(buffer);
                    outputStream.flush();
                }
            } catch (IOException e) {
                logger.error("failed to handle the read thread",e);
            }

        });
        read.start();
    }

    private void startWriteThread17(Socket socket) throws IOException {
        OutputStream socketOut = socket.getOutputStream();

        Thread write = new Thread(() -> {
            Thread.currentThread().setName("LibJava-debug-socket17-read-" + deviceUDID);

            byte[] buffer = new byte[1024];
            int bytesRead;

            try {
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    byte[] actualData = Arrays.copyOf(buffer, bytesRead);
                    logger.info("<<=========== read {} bytes data from device \n{}", bytesRead,HexDump.hexDump2(actualData).trim());
                    socketOut.write(actualData);
                    socketOut.flush();

                }
            } catch (IOException e) {
                logger.error("failed to handle the write thread 17",e);
            }

        });
        write.start();
    }


    @Override
    public void close() throws IOException {
        super.close();
        client.getLockdownStream().close();

    }
}
