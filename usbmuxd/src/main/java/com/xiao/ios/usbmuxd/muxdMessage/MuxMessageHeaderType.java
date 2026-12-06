package com.xiao.ios.usbmuxd.muxdMessage;

public enum MuxMessageHeaderType {

    PLIST(8);
    private final int value;

    MuxMessageHeaderType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }
}
