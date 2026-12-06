package com.xiao.ios.usbmuxd.muxdMessage;

import com.google.gson.annotations.SerializedName;

public enum MuxdError {
    @SerializedName("0")
    SUCCESS(0),
    @SerializedName("1")
    BAD_COMMAND(1),
    @SerializedName("2")
    BAD_DEVICE(2),
    @SerializedName("3")
    CONNECTION_REFUSED(3),
    @SerializedName("6")
    BAD_VERSION(6);

    private final int value;

    public int getValue() {
        return value;
    }

    MuxdError(int value) {
        this.value = value;
    }
}
