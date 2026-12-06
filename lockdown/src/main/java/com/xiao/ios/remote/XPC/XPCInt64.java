package com.xiao.ios.remote.XPC;

public record XPCInt64(long value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_INT64;
    }

    @Override
    public String toString() {
        return  value + "I";

    }
}