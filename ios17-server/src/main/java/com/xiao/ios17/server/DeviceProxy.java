package com.xiao.ios17.server;


import io.github.isotes.net.tun.io.Packet;
import io.github.isotes.net.tun.io.TunDevice;
import org.apache.commons.lang.SystemUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.Socket;
import java.util.List;


// proxy tuntap device for windows and linux & Mac
public class DeviceProxy {

    private static final Logger logger = LoggerFactory.getLogger(DeviceProxy.class);
    private static final Object locker = new Object();

    private TunDevice tunDevice; // for linux
    private MacTunDevice macTunDevice;
    private WinTunDevice winTunDevice; // for windows

    public boolean threadRunning = false;

    private String address;
    private int mtu;
    private String name;
    private int tunId;
    private Socket socket;

    public String getDeviceUUID() {
        return deviceUUID;
    }

    public void setDeviceUUID(String deviceUUID) {
        this.deviceUUID = deviceUUID;
    }

    public void setSocket(Socket socket) {
        this.socket = socket;
    }

    private String deviceUUID;

    public DeviceProxy(int id, String name, int mtu, String address) throws IOException {
        logger.info("[{}] Tunnel for {} created.", name, address);
        this.tunId = id;
        this.name = name;
        this.address = address;
        this.mtu = mtu;
        prepareTunDevice();
    }

    public void prepareTunDevice() throws IOException {
        if (isUnix()) {
            prepareUnixTunDevice();
        } else if (SystemUtils.IS_OS_WINDOWS) {
            prepareWinTunDevice();
        }
    }

    private void prepareWinTunDevice() {
        winTunDevice = new WinTunDevice(tunId, name);
        winTunDevice.setAddress(address);
        winTunDevice.setReadMtu(mtu);

    }

    private void prepareUnixTunDevice() throws IOException {
        if (SystemUtils.IS_OS_MAC) {
            macTunDevice = MacTunDevice.open(this.tunId, this.mtu);
            this.name = macTunDevice.getName();
        } else {
            tunDevice = TunDevice.open(this.tunId);
            tunDevice.setReadMtu(this.mtu);
        }
    }

    public String getName() {
        return this.name;
    }

    public void write(byte[] data) {
        try {
            if (SystemUtils.IS_OS_MAC) {
                macTunDevice.write(data);
            } else if (isUnix()) {
                tunDevice.write(data);
            }
            if (SystemUtils.IS_OS_WINDOWS) {
                winTunDevice.write(data);
            }
        } catch (IOException e) {
            logger.error("Failed to write data to tun device.", e);
        }
    }

    public byte[] read() throws IOException {
        if (SystemUtils.IS_OS_MAC) {
            return macTunDevice.readIPv6Packet();
        }
        if (isUnix()) {
            Packet packet = tunDevice.readIPv6Packet();
            return packet.bytes();
        }
        if (SystemUtils.IS_OS_WINDOWS) {
            return winTunDevice.read();
        }
        logger.error("Unknown OS");
        return new byte[0];
    }

    public void close() throws IOException {
        logger.info("[{}] TunDevice address = {} for device {} closed.", name, address, deviceUUID);
        this.threadRunning = false;
        if (SystemUtils.IS_OS_MAC) {
            try {
                socket.close();
            } finally {
                macTunDevice.close();
            }
            return;
        }
        socket.close();
        if (isUnix()) {
            String iName = tunDevice.getName();
            Boolean needClose = true;
            while (needClose) {
                try {
                    List<String> interfaceNames = TunDeviceServerSocket.activeInterfaceNames();
                    if (interfaceNames.contains(iName)) {
                        logger.info("about to close {}", iName);
                        tunDevice.close();
                        if (SystemUtils.IS_OS_MAC) {
                            exec("sudo", "ifconfig", iName, "delete");
                        } else {
                            exec("sudo", "ip", "link", "delete", iName);
                        }
                    } else {
                        logger.info("{} was closed successfully", iName);
                        needClose = false;
                    }
                } catch (Exception e) { // ignore
                    logger.error("close {} failed with:", iName, e);
                }
                try {
                    Thread.sleep(2000);
                } catch (Exception e1) {

                }
            }
        }
        if (SystemUtils.IS_OS_WINDOWS) {
            winTunDevice.close();
        }
    }

    public void config() throws IOException {
        if (isUnix()) {
            InetAddress inetAddress = InetAddress.getByName(this.address);
            config(SystemUtils.IS_OS_MAC ? macTunDevice.getName() : tunDevice.getName(), inetAddress);
        }
        if (SystemUtils.IS_OS_WINDOWS) {
            this.winTunDevice.config();
        }
    }

    private void config(String name, InetAddress inetAddress) throws IOException {
        if (SystemUtils.IS_OS_MAC) {
            if (inetAddress instanceof Inet6Address) {
                exec("sudo", "ifconfig", name, "inet6", inetAddress.getHostAddress(), "prefixlen", "64");
                exec("sudo", "ifconfig", name, "mtu", String.valueOf(this.mtu), "up");
            }
        } else {
            if (inetAddress instanceof Inet6Address) {
                exec("sudo", "ip", "-6", "addr", "add", inetAddress.getHostAddress() + "/64", "dev", name);
                exec("sudo", "ip", "link", "set", "dev", name, "mtu", String.valueOf(this.mtu), "up");
                // add deviceUDID to it
                exec("sudo", "ip", "link", "set", "dev", name, "alias", deviceUUID);
                // use  ip -details link show lo it
            } else {
                exec("sudo", "ip", "addr", "add", inetAddress.getHostAddress() + "/24", "dev", name);
                exec("sudo", "ip", "link", "set", "dev", name, "mtu", String.valueOf(this.mtu), "up");
            }
        }
    }

    public static boolean isUnix() {
        return (SystemUtils.IS_OS_LINUX || SystemUtils.IS_OS_MAC);
    }

    private static void exec(String... command) throws IOException {
        synchronized (locker) {
            try {
                new ProcessBuilder(command).start();
            } catch (Exception e) {
                throw new IOException("Executing '" + String.join(" ", command) + "' failed");
            }
        }
    }
}
