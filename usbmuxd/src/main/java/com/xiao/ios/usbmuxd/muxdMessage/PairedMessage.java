package com.xiao.ios.usbmuxd.muxdMessage;

import com.google.gson.annotations.SerializedName;

public class PairedMessage extends Message {
    @SerializedName("Properties")
    public DeviceProperties Properties;
    public PairedMessage() {
        this.messageType = MessageType.PAIRED;
    }
}
