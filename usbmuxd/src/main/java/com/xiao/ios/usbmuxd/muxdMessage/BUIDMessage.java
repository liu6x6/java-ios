package com.xiao.ios.usbmuxd.muxdMessage;

public class BUIDMessage extends Message{
    public String BUID;

    public BUIDMessage() {
        this.messageType = MessageType.READ_BUID;
    }
}
