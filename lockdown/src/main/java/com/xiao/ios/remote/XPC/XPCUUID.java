package com.xiao.ios.remote.XPC;

import java.util.UUID;

public record XPCUUID(UUID value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_UUID;
    }

    @Override
    public String toString() {
        return "XPCUUID: " + value.toString();

    }
}