package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

public class XCTTestException extends Exception {

    public XCTTestException(String errorMsg) {
        super(errorMsg);
    }

    public XCTTestException(Throwable t) {
        super(t);
    }

    public XCTTestException(String errorMsg, Throwable t) {
        super(errorMsg, t);
    }
}
