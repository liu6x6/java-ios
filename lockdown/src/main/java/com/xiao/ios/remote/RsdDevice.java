package com.xiao.ios.remote;

import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

public class RsdDevice {

    private static final Logger logger = LoggerFactory.getLogger(RsdDevice.class);

    public String getDeviceUDID() {
        return deviceUDID;
    }

    public final String deviceUDID;
    public final String untrustedAddress;
    public int tunnelServicePort;
    public volatile int status = 0;
    public String tunnelAddress;
    public int tunnelPort;
    public volatile RemoteServiceDiscoveryService trustedRsd;

    private DeviceTunnel remoteTunnel;
    public final CompletableFuture<RsdDevice> tunnelReady = new CompletableFuture<>();

    public RsdDevice(String untrustedAddress, String deviceUDID) {
        this.untrustedAddress = untrustedAddress;
        this.deviceUDID = deviceUDID;
    }

    public DeviceTunnel getRemoteTunnel() {
        return remoteTunnel;
    }

    public void setRemoteTunnel(DeviceTunnel remoteTunnel) {
        this.remoteTunnel = remoteTunnel;
    }

    public void destroyDevice() {
        tunnelReady.completeExceptionally(new IOException("Device tunnel closed"));
        status = -1;
        if (trustedRsd != null) {
            trustedRsd.close();
        }
        if (this.remoteTunnel != null) {
            this.remoteTunnel.close();
        }
    }

    public void connectTrustedRsd() throws IOException {
        logger.info("Executing connectTrustedRsd with address = {}, port = {} ......", tunnelAddress, tunnelPort);
        trustedRsd = new RemoteServiceDiscoveryService(tunnelAddress, tunnelPort);
        trustedRsd.connect();
    }
}
