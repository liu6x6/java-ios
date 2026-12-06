package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum KeyModifier {

    CAPS_LOCK("CapsLock"),
    CONTROL("Control"),
    SHIFT("Shift"),
    META("Meta"),
    ALT("Alt");


    private final String type;

    KeyModifier(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return type;
    }
}
