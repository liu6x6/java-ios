package com.xiao.ios.remote.XPC;

import java.util.List;

public record XPCArray(List<XPCObject> value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_ARRAY;
    }

    @Override
    public String toString() {

        if (value.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < value.size(); i++) {
            sb.append(value.get(i).toString());
            if (i < value.size() - 1) {
                sb.append(", ");
            }
        }
        sb.append("]");
        return sb.toString();

    }
}