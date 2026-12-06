package com.xiao.ios.lockdown;

public class LockdownException extends Exception{
    public LockdownException(String errorMsg){
        super(errorMsg);
    }

    public LockdownException(Throwable t) {
        super(t);
    }

    public LockdownException(String errorMsg, Throwable t) {
        super(errorMsg, t);
    }
}
