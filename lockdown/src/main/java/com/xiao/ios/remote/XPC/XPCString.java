package com.xiao.ios.remote.XPC;

public record XPCString(String value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_STRING;
    }

    @Override
    public String toString() {
        return  "\"" + value + "\"";

    }
}
