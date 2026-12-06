package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.location.LocationClient;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;

import java.io.IOException;

public class IdeviceLocation extends BaseDeviceTool {

    private final LocationClient locationClient;

    public IdeviceLocation(RsdDevice rsdDevice) {
         super(rsdDevice);
        try {
            locationClient = LocationClient.create(rsdDevice);
        } catch (IOException e) {
            logger.error("RemoteServiceConnectionException caught!", e);
            Entrance.removeDevice(device.getUDID());
            throw new RuntimeException(e);
        }
    }

    public IdeviceLocation(String deviceUDID) throws IOException {
        super(deviceUDID);
        prepareDevice();
        locationClient = LocationClient.create(device);
    }

    public void setLocation(double latitude, double longitude) throws IOException {
        locationClient.setLocation(latitude, longitude);
    }

    public void stop() throws IOException {
        locationClient.stop();
    }
}
