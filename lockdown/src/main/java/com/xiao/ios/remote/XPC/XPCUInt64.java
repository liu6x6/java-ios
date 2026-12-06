package com.xiao.ios.remote.XPC;

public record XPCUInt64(long value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_UINT64;
    }

    @Override
    public String toString() {
        return  value  + "I";
    }
}