package com.xiao.ios.usbmuxd;

public enum ConnectionType {
    USB(1), Network(2);

    private final int value;

    ConnectionType(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

}
