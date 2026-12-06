package com.xiao.ios.lockdown.lockdownService.afc;

public class AFCException  extends Exception {
    public AFCException(String message) {
        super(message);
    }

    public AFCException(String message, Throwable throwable) {
        super(message, throwable);
    }
}
