package com.xiao.ios.lockdown.lockdownService.location;

import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class LocationClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(LocationClient.class);
    private static final String SERVICE_NAME = "com.apple.dt.simulatelocation";
    private static final int UPDATE_LOCATION = 0;
    private static final int STOP_LOCATION_SERVICE = 1;

    public LocationClient(LockdownStream stream) {
        super(stream);
    }

    public static LocationClient create(MuxdDeviceInfos device) throws IOException {
        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create()) {
            LockdownStream lockdownStream = LockdownClient.connect(device, SERVICE_NAME,muxdClient);
            return new LocationClient(lockdownStream);
        }
    }

    // for >= iOS17, We need use RSD to do it
    public static LocationClient create(RsdDevice rsdDevice) throws IOException {
        String host = rsdDevice.tunnelAddress;
        int port = rsdDevice.trustedRsd.getServicePort(Instruments.RSD_SERVICE_NAME);
        return new LocationClient(RSDClient.createRSDLockdownStream(host, port, "RSD-LocationClient"));
    }

    public void setLocation(double latitude, double longitude) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(UPDATE_LOCATION);
        byte[] sendingBytes = buffer.array();
        getLockdownStream().getRawStream().write(sendingBytes);
        writeNumber(latitude);
        writeNumber(longitude);
    }

    public void stop() throws IOException {
        logger.info("going to stop the setLocation");
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(STOP_LOCATION_SERVICE);
        byte[] sendingBytes = buffer.array();
        getLockdownStream().getRawStream().write(sendingBytes);
    }

    private void writeNumber(double value) throws IOException {
        String valueAsString = String.valueOf(value);
        byte[] data = valueAsString.getBytes();
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(data.length);
        byte[] sendingBytes = buffer.array();
        getLockdownStream().getRawStream().write(sendingBytes);
        getLockdownStream().getRawStream().write(data);
    }
}
