package com.xiao.ios.usbmuxd.muxdMessage;

public class AttachedMessage extends DeviceMessage {
    public AttachedMessage() {
        this.messageType = MessageType.ATTACHED;
    }
}
