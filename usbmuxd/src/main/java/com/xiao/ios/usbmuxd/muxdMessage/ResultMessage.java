package com.xiao.ios.usbmuxd.muxdMessage;

public class ResultMessage extends Message {
    public MuxError Number;

    public ResultMessage() {
        this.messageType = MessageType.RESULT;
    }
}
