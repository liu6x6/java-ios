package com.xiao.ios.usbmuxd.exception;

public class PairRecordException extends Exception {
    public PairRecordException(String errMsg) {
        super(errMsg);
    }

    public PairRecordException(String message, Throwable cause) {
        super(message, cause);
    }
}
