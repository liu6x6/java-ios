package com.xiao.idb.utils;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.UserspaceTunnel;
import com.xiao.ios.tools.BaseDeviceTool;
import com.xiao.idb.utils.goUtils.RSDDeviceStartHelper;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.Socket;
import java.net.Proxy;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class XPCHelper {

    private static final Logger logger = LoggerFactory.getLogger(XPCHelper.class);

    public static boolean isVersionGreatThan17(String deviceId)  {

        int version = 0;
        try {
            version = getVersion(deviceId);
            return version >= 17;
        } catch (IOException | LockdownException e) {
            logger.error("Failed to get iOS version",e);
        }

        return false;
    }

    public static int getVersion(String deviceId) throws IOException, LockdownException {
        try( BaseDeviceTool deviceTool = new BaseDeviceTool(deviceId)) {
            deviceTool.prepareDevice();
            deviceTool.prepareLockdown();
            Version iosVersion = deviceTool.getLockdownClient().getProductVersion();
            return iosVersion.getMajor();
        } catch (LockdownException e) {
            logger.error("could not get lockdown version");
            throw new RuntimeException(e);
        }
    }


    private static boolean isServerRunning(String host, int port) {
        try (Socket socket = new Socket(Proxy.NO_PROXY)) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (IOException e) {
            return false;
        }
    }


    public static RsdDevice prepareXPC(String deviceId) {
        String local = "127.0.0.1";
        RsdDevice rsdDevice = Entrance.getDeviceManager().get(deviceId);

        if (rsdDevice != null && rsdDevice.status == 2) {
            return rsdDevice;
        }

        String mode = UserspaceTunnel.mode();
        if (mode.equals("userspace")) {
            return prepareXPCDL(deviceId);
        }

        if (mode.equals("kernel")) {
            if (!isServerRunning(local, 58784)) {
                throw new IllegalStateException("Kernel tunnel mode requires ios17-server on 127.0.0.1:58784");
            }
            MyLogger.logInfo("ios17-server is running");
            return prepareXPCDL(deviceId);
        }
        if (isServerRunning(local,60105)) {
            try {
                MyLogger.logInfo("go tunnel server is running");
                return prepareXPCGO(deviceId);
            } catch (IOException | InterruptedException e) {
                logger.error("Couldn't prepare rsd for go",e);
            }

        }
        else if (isServerRunning(local,49151)) {
            try {
                MyLogger.logInfo("pmd3 tunnel server is running");

                return prepareXPCPMD3(deviceId);
            }catch (IOException | InterruptedException e) {
                logger.error("could prepare rsd for pmd3",e);
            }

        }else {
            MyLogger.logError("External tunnel mode requires a go-ios or pymobiledevice3 tunnel server");
        }

        return null;
    }

    public static RsdDevice prepareXPCDL(String deviceId) {
        if (UserspaceTunnel.mode().equals("external")) {
            throw new IllegalStateException("External mode cannot start a Java-managed device tunnel");
        }
        RsdDevice existing = Entrance.getDeviceManager().get(deviceId);
        if (existing != null && existing.status == -1) {
            Entrance.removeDevice(deviceId);
        }
        Entrance.addLockdownDevice(deviceId);
        RsdDevice rsdDevice = Entrance.getDeviceManager().get(deviceId);
        try {
            return rsdDevice.tunnelReady.get(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Entrance.removeDevice(deviceId);
            throw new IllegalStateException("Interrupted while preparing the device tunnel", e);
        } catch (ExecutionException | TimeoutException e) {
            Entrance.removeDevice(deviceId);
            throw new IllegalStateException("Cannot prepare device tunnel; USB lockdown tunneling requires iOS 17.4+, "
                    + "Developer Mode and an unlocked device", e);
        }
    }

    public static RsdDevice prepareXPCGO(String deviceId) throws IOException, InterruptedException {
        RSDDeviceStartHelper.getSharedinstance().setClient(RSDDeviceStartHelper.Client.go);
        RsdDevice rsdDevice =  RSDDeviceStartHelper.prepareRSDDevice(deviceId);
        rsdDevice.status = 2;
        return rsdDevice;

    }

    public static RsdDevice prepareXPCPMD3(String deviceId) throws IOException, InterruptedException {
        RSDDeviceStartHelper.getSharedinstance().setClient(RSDDeviceStartHelper.Client.py3);
        RsdDevice rsdDevice =  RSDDeviceStartHelper.prepareRSDDevice(deviceId);
        rsdDevice.status = 2;
        return rsdDevice;

    }
}
