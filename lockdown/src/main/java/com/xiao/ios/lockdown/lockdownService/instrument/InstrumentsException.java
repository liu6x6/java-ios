package com.xiao.ios.lockdown.lockdownService.instrument;

public class InstrumentsException extends Exception {

    public InstrumentsException(String message) {
        super(message);
    }

    public InstrumentsException(String message, Throwable t) {
        super(message, t);
    }

    public InstrumentsException(Throwable t) {
        super(t);
    }
}