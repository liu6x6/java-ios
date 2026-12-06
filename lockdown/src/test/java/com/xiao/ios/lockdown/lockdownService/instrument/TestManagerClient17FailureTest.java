package com.xiao.ios.lockdown.lockdownService.instrument;

import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.RsdDeviceRegistry;
import com.xiao.ios.usbmuxd.DeviceEndpoints;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import org.testng.annotations.Test;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.*;

public class TestManagerClient17FailureTest {
    @Test
    public void removesTheDeviceAndClosesItsTunnelWhenRsdConnectionFails() throws Exception {
        String deviceId = "test-manager-failure-device";
        String address = "fd76::1";
        DeviceEndpoints.Endpoint endpoint = new DeviceEndpoints.Endpoint(
                new InetSocketAddress("127.0.0.1", 1), new byte[32]);
        DeviceEndpoints.register(address, endpoint);
        DeviceEndpoints.unregister(address, endpoint);

        MuxdDeviceInfos device = mock(MuxdDeviceInfos.class);
        when(device.getUDID()).thenReturn(deviceId);
        AtomicBoolean tunnelClosed = new AtomicBoolean();
        RsdDevice rsdDevice = new RsdDevice("test", deviceId);
        rsdDevice.setRemoteTunnel(() -> tunnelClosed.set(true));
        RsdDeviceRegistry.devices().put(deviceId, rsdDevice);
        try {
            assertThrows(RuntimeException.class, () -> TestManagerClient17.create(device, address, 12345));
            assertTrue(tunnelClosed.get());
            assertTrue(rsdDevice.tunnelReady.isCompletedExceptionally());
            assertFalse(RsdDeviceRegistry.devices().containsKey(deviceId));
        } finally {
            RsdDeviceRegistry.remove(deviceId);
        }
    }
}
