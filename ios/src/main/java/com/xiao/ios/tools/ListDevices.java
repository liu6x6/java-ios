package com.xiao.ios.tools;

import com.xiao.ios.usbmuxd.ConnectionType;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ListDevices {

    private List<MuxdDeviceInfos> cacheDevices = new ArrayList<>();
    private long cacheDevicesTimestamp = 0;

    public Map<Integer, String> getDeviceMap() {
        List<MuxdDeviceInfos> devices = getDeviceInfos();
        return devices.stream().collect(Collectors.toMap(MuxdDeviceInfos::getDeviceID, MuxdDeviceInfos::getUDID));
    }

    public List<MuxdDeviceInfos> getDeviceInfos() {
        long now = System.currentTimeMillis();
        if (now - cacheDevicesTimestamp > 1000L) {
            try (MuxdClient client = new MuxdClient("N/A", "getDeviceMap")) {
                cacheDevices = client.listDevice(ConnectionType.USB);
                cacheDevicesTimestamp = now;
            } catch (IOException e) {
                return new ArrayList<>();
            }
        }
        return cacheDevices;
    }
}