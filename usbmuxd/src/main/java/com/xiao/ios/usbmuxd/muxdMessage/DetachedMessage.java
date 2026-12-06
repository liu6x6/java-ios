package com.xiao.ios.usbmuxd.muxdMessage;

import com.google.gson.annotations.SerializedName;

public class DetachedMessage extends Message {
    @SerializedName("Properties")
    public DeviceProperties Properties;

    public DetachedMessage() {
        this.messageType = MessageType.DETACHED;
    }
}
