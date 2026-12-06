package com.xiao.ios.remote.XPC;

public record XPCBool(boolean value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_BOOL;
    }

    @Override
    public String toString() {
        return  value ? "true" : "false";
    }
}