package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.deviceproxy.CDTunnelPacket;
import com.xiao.ios.lockdown.lockdownService.deviceproxy.DeviceLockdownTunnelProxyClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.TunTapManager;
import com.xiao.ios.remote.TunTapInterface;
import com.xiao.ios.remote.UserspaceTunnel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

public class DeviceLockdownTunnel extends BaseDeviceTool implements TunTapInterface {

    private static final Logger logger = LoggerFactory.getLogger(DeviceLockdownTunnel.class);
    private final DeviceLockdownTunnelProxyClient deviceLockdownTunnelProxyClient;

    private TunTapManager tunTapManager;
    private UserspaceTunnel userspaceTunnel;

    public UserspaceTunnel getUserspaceTunnel() { return userspaceTunnel; }

    private InputStream inputStream;
    private OutputStream outputStream;

    public DeviceLockdownTunnel(String deviceUDID) throws LockdownException, IOException, DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        MuxdClient proxyClient = null;
        try {
            if (!checkVersionBiggerThan174()) {
                throw new LockdownException("USB lockdown tunneling requires iOS 17.4+");
            }
            proxyClient = MuxdDeviceClientFactory.create(deviceUDID, "DeviceProxy");
            deviceLockdownTunnelProxyClient = DeviceLockdownTunnelProxyClient.create(device, proxyClient);
            addServiceClient(deviceLockdownTunnelProxyClient);
        } catch (IOException | LockdownException | DeviceScreenLockException | RuntimeException | LinkageError e) {
            if (proxyClient != null) {
                try {
                    proxyClient.close();
                } catch (IOException closeError) {
                    e.addSuppressed(closeError);
                }
            }
            try {
                close();
            } catch (IOException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }
    }


    public CDTunnelPacket readServerAddressPacket() throws IOException {
        var socket = getStream().getSocket();
        int previousTimeout = socket.getSoTimeout();
        socket.setSoTimeout(10000);
        try {
            return deviceLockdownTunnelProxyClient.readTunAddressPacket();
        } finally {
            if (!socket.isClosed()) {
                socket.setSoTimeout(previousTimeout);
            }
        }
    }

    public Map<String,Object> readMap() throws IOException {
        return readServerAddressPacket().getBodyMap();
    }

    public String getAddress() throws IOException {
        var address = readMap().get("serverAddress").toString();
        logger.info("serverAddress = {}",address);
        return address;
    }

    public void startTunnel(String mtuAddress, int mtu) throws IOException {
        if (!UserspaceTunnel.mode().equals("kernel")) {
            throw new IOException("The two-argument startTunnel requires kernel mode; userspace requires serverAddress");
        }
        this.tunTapManager = new TunTapManager(mtuAddress, mtu,this.deviceUDID);
        this.tunTapManager.open(this);
    }

    public void startTunnel(String localAddress, String serverAddress, int mtu) throws IOException {
        if (UserspaceTunnel.isEnabled()) {
            this.userspaceTunnel = new UserspaceTunnel(localAddress, serverAddress, mtu,
                    getStream().getInputStream(), getStream().getOutputStream(), this::close);
        } else {
            startTunnel(localAddress, mtu);
        }
    }

    public void stopTunnel() {
        if (this.userspaceTunnel != null) {
            this.userspaceTunnel.close();
        }
        if (this.tunTapManager != null) {
            this.tunTapManager.close();
        }
        try {
            this.close();
        } catch (IOException e) {
            logger.error("Failed to close device lockdown tunnel proxy client.", e);
        }
    }

    private Stream getStream() {
        return deviceLockdownTunnelProxyClient.getStream();
    }

    @Override
    public InputStream getInputStream() {
        if (inputStream == null) {
            try {
                inputStream = getStream().getInputStream();
            } catch (IOException e) {
                logger.error("Failed to get inputStream.", e);
            }
        }
        return this.inputStream;
    }

    @Override
    public OutputStream getOutputStream() {
        if (outputStream == null) {
            try {
                outputStream = getStream().getOutputStream();
            } catch (IOException e) {
                logger.error("Failed to get outputStream.", e);
            }
        }
        return this.outputStream;
    }
}
