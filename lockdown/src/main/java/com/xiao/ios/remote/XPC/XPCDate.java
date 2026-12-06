package com.xiao.ios.remote.XPC;

import java.time.Instant;

public record XPCDate(Instant value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_DATE;
    }

    @Override
    public String toString() {
        return "XPCDate: [" + value + "]";

    }
}