package com.xiao.ios.remote.XPC;


import com.xiao.ios.util.HexDump;

import java.io.IOException;

public record XPCData(byte[] value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_DATA;
    }

    @Override
    public String toString() {
        String data = "hex:";
        try {
           data = HexDump.hexDump2(value);
        } catch (IOException e) {}
        return "XPCData : \n" + data;
    }

}