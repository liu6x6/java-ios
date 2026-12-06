package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum By {
    ID("id"),
    XPATH("xpath"),
    LINK_TEXT("link text"),
    PARTIAL_LINK_TEXT("partial link text"),
    NAME("NAME"),
    TAG_NAME("tag name"),
    CLASS_NAME("class name"),
    CSS_SELECTOR("css selector");


    private final String type;

    By(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return type;
    }
}
