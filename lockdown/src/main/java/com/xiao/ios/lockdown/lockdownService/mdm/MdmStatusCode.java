package com.xiao.ios.lockdown.lockdownService.mdm;

public enum MdmStatusCode {

    ACKNOWLEDGED(0),
    CERTIFICATE_REJECTED(1),
    ERROR(2);

    private final int value;

    MdmStatusCode(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

}
