package com.xiao.ios.usbmuxd.muxdMessage;

import com.google.gson.annotations.SerializedName;
import java.util.Collection;

public class ListDevicesMessage extends Message {
    @SerializedName("DeviceList")
    public Collection<AttachedMessage> deviceList;
}
