package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum KeyboardInteractionType {

    KEY_PRESS("KeyPress"),
    KEY_RELEASE("KeyRelease"),
    INSERT_BY_KEY("InsertByKey");

    private final String type;

    KeyboardInteractionType(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return type;
    }
}
