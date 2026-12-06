package com.xiao.ios.lockdown.lockdownService.instrument.message;

public enum DTXMessageType {
    INVOKE_METHOD_REQUEST((byte) 2),
    INVOKE_METHOD_RESULT_1((byte) 1),
    INVOKE_METHOD_RESULT((byte) 3),
    COMPRESSED_INVOKE_METHOD_RESULT((byte) 7),
    ERROR((byte) 4),
    NO_DATA_0((byte) 0),
    NO_DATA_5((byte) 5);

    private final byte rawType;

    /*
     * @param rank should be byte
     */
    DTXMessageType(byte rawType) {
        this.rawType = rawType;
    }

    public byte getRawType() {
        return rawType;
    }
}
