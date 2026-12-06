package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum MouseInteraction {
    MOVE("Move"),
    DOWN("Down"),
    UP("Up"),
    SINGLE_CLICK("SingleClick"),
    DOUBLE_CLICK("DoubleClick");


    private final String type;

    MouseInteraction(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return type;
    }

}
