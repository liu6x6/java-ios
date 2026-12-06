package com.xiao.ios.lockdown.lockdownService.deviceproxy;

import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.IOException;
import java.util.HashMap;

public class DeviceLockdownTunnelProxyClient extends BaseLockdownClient {

    private static final String SERVICE_NAME = "com.apple.internal.devicecompute.CoreDeviceProxy";

    public DeviceLockdownTunnelProxyClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public Stream getStream() {
        return this.getLockdownStream().getRawStream();
    }

    public static DeviceLockdownTunnelProxyClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException, IOException {
        LockdownClient lockdownClient = LockdownClient.connectService(device, SERVICE_NAME, muxdClient);
        if (lockdownClient == null) {
            throw new IOException("Cannot connect to the device CoreDeviceProxy service");
        }
        return new DeviceLockdownTunnelProxyClient(lockdownClient);
    }

    private byte[] buildCDTunnelData() {
        var map = new HashMap<String,Object>();
        map.put("type","clientHandshakeRequest");
        map.put("mtu",16000);

        CDTunnelPacket packet = new CDTunnelPacket( null);
        packet.setBodyFromMap(map);
        return packet.getBytes();
    }


    public CDTunnelPacket readTunAddressPacket() throws IOException {
        byte[]  request = buildCDTunnelData();
        getLockdownStream().writeBytes(request);
        CDTunnelPacket packet = CDTunnelPacket.read(getStream().getInputStream());
        packet.updateForResponse();
        return packet;
    }



}
