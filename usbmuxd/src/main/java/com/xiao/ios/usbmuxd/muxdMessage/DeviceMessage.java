package com.xiao.ios.usbmuxd.muxdMessage;

import com.google.gson.annotations.SerializedName;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;

public class DeviceMessage extends Message {
    @SerializedName("DeviceID")
    public int deviceId;
    @SerializedName("Properties")
    public DeviceProperties properties;

    public int getDeviceId() {
        return deviceId;
    }

    public String getDeviceUDID() {
        if (properties != null) {
            String serialNumber = properties.UDID != null ? properties.UDID : properties.SerialNumber;
            return MuxdDeviceInfos.patchUdid(serialNumber);
        }
        return null;
    }
}
