package com.xiao.ios.lockdown.lockdownService.instrument.message;

public enum ReplyExpectation {

    EXPECTS_REPLY((byte) 0x10),
    DOES_NOT_EXPECT_REPLY((byte) 0),
    COMPRESSED_DOES_NOT_EXPECT_REPLY((byte) 7);

    private final byte rawType;

    ReplyExpectation(byte rawType) {
        this.rawType = rawType;
    }

    public int getValue() {
        return rawType;
    }
}
