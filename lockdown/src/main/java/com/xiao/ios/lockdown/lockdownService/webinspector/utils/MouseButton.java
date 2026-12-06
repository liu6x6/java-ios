package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum MouseButton {
    NONE("None"),
    LEFT("Left"),
    MIDDLE("Middle"),
    RIGHT("Right");


    private final String type;

    MouseButton(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return type;
    }
}
