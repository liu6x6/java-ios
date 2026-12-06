package com.xiao.ios.remote;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.UnexpectedXPCResponseException;
import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.services.CoreDeviceTunnelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.atomic.AtomicBoolean;

public class RemoteTunnel implements Runnable, DeviceTunnel {
    private static final Logger logger = LoggerFactory.getLogger(RemoteTunnel.class);

    private final RsdDevice rsdDevice;
    private CoreDeviceTunnelService coreDeviceTunnelService;

    private boolean usingLockdown = false;
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile Thread runner;

    public RemoteTunnel(RsdDevice rsdDevice) {
        this.rsdDevice = rsdDevice;
        this.rsdDevice.status = 1;
        this.coreDeviceTunnelService = new CoreDeviceTunnelService(rsdDevice.untrustedAddress, rsdDevice.tunnelServicePort);
    }

    public RemoteTunnel(RsdDevice rsdDevice, boolean usingLockdown) {
        this.rsdDevice = rsdDevice;
        this.rsdDevice.status = 1;
        this.coreDeviceTunnelService = new CoreDeviceTunnelService();
        this.usingLockdown = usingLockdown;
    }

    public void setUsingLockdown(boolean usingLockdown) {
        this.usingLockdown = usingLockdown;
    }

    @Override
    public void run() {
        runner = Thread.currentThread();
        try {
            if (closed.get()) {
                return;
            }
            if (!usingLockdown) {
                runNormal();
            } else {
                runLockdownTunnel();
            }
        } catch (DeviceScreenLockException | RuntimeException | LinkageError e) {
            logger.error("Cannot start tunnel for device {}", rsdDevice.deviceUDID, e);
            fail(e);
        } finally {
            runner = null;
        }
    }

    private void runNormal() {
        try {
            coreDeviceTunnelService.connect();
            if (!coreDeviceTunnelService.executePairingFlow()) {
                coreDeviceTunnelService.disconnect();
                coreDeviceTunnelService = new CoreDeviceTunnelService(this.rsdDevice.untrustedAddress, this.rsdDevice.tunnelServicePort);
                coreDeviceTunnelService.connect();
                coreDeviceTunnelService.executePairingFlow();
            }
            InetSocketAddress tunnelServerAddress = coreDeviceTunnelService.startTunnel();
            this.rsdDevice.tunnelAddress = tunnelServerAddress.getAddress().getHostAddress();
            this.rsdDevice.tunnelPort = tunnelServerAddress.getPort();
            ready();
            logger.info("finished running normalTunnel {} ",tunnelServerAddress);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            fail(ex);
        } catch (IOException | XPCException | UnexpectedXPCResponseException | NoSuchAlgorithmException e) {
            logger.error("Error while establishing tunnel.", e);
            fail(e);
        }
    }

    private void runLockdownTunnel() throws DeviceScreenLockException {
        try {
            InetSocketAddress tunnelServerAddress = coreDeviceTunnelService.startLockdownTunnel(rsdDevice.deviceUDID);
            this.rsdDevice.tunnelAddress = tunnelServerAddress.getAddress().getHostAddress();
            this.rsdDevice.tunnelPort = tunnelServerAddress.getPort();
            ready();
            logger.info("finished running LockdownTunnel {} ",tunnelServerAddress);
        } catch (IOException | LockdownException e) {
            logger.error("Error while establishing tunnel", e);
            fail(e);
        }
    }

    private void ready() {
        UserspaceTunnel tunnel = coreDeviceTunnelService.getUserspaceTunnel();
        boolean published;
        synchronized (rsdDevice) {
            published = !closed.get() && (tunnel == null || !tunnel.termination().isDone());
            if (published) {
                rsdDevice.status = 2;
                rsdDevice.tunnelReady.complete(rsdDevice);
            }
        }
        if (!published) {
            fail(new IOException("Device tunnel closed during startup"));
            return;
        }
        if (tunnel != null) {
            tunnel.termination().whenComplete((ignored, error) -> {
                synchronized (rsdDevice) {
                    rsdDevice.status = -1;
                    if (error != null) {
                        rsdDevice.tunnelReady.completeExceptionally(error);
                    }
                }
                if (rsdDevice.trustedRsd != null) {
                    rsdDevice.trustedRsd.close();
                }
            });
        }
    }

    private void fail(Throwable error) {
        closed.set(true);
        synchronized (rsdDevice) {
            rsdDevice.status = -1;
            rsdDevice.tunnelReady.completeExceptionally(error);
        }
        coreDeviceTunnelService.close();
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        synchronized (rsdDevice) {
            rsdDevice.status = -1;
            rsdDevice.tunnelReady.completeExceptionally(new IOException("Device tunnel closed"));
        }
        this.coreDeviceTunnelService.close();
        if (runner != null && runner != Thread.currentThread()) {
            runner.interrupt();
        }
    }
}
