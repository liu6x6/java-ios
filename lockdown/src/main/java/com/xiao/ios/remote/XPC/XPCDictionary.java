package com.xiao.ios.remote.XPC;


import java.util.Map;

public record XPCDictionary(Map<String, XPCObject> value) implements XPCObject {
    @Override
    public XPCType type() {
        return XPCType.XPC_DICTIONARY;
    }

    @Override
    public String toString() {
        return toString(value,0);
    }

    private  String toString(Map<?, ?> map, int indentLevel) {
        if (map == null) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder("{\n");
        String indent = " ".repeat(indentLevel*4);

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            sb.append(indent).append("    "); // Add 4 spaces for each level
            sb.append("\""+entry.getKey()+"\"").append(": ");
            if (entry.getValue() instanceof Map<?, ?>) {
                sb.append(toString((Map<?, ?>) entry.getValue(), indentLevel + 1));
            } else {
                sb.append(entry.getValue());
            }
            sb.append(",\n");
        }
        // Remove the last comma and newline
        if (!map.isEmpty()) {
            sb.setLength(sb.length() - 2);
            sb.append("\n");
        }
        sb.append(indent).append("}");
        return sb.toString();
    }
}