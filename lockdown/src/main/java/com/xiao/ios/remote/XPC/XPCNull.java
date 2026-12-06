package com.xiao.ios.remote.XPC;

public record XPCNull() implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_NULL;
    }

    @Override
    public String toString() {
        return " XPCNull ";
    }
}