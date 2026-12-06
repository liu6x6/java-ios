package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;

public class LockdownResponse<T> extends LockdownMessage {

    public String Domain;
    public String Key;
    public String Type;

    public Object Value;
    public String Error;

    public LockdownResponse(NSDictionary dictionary) {
        NSObject d = dictionary.get("Domain");
        if (d != null) {
            Domain = d.toJavaObject(String.class);
        }

        NSObject k = dictionary.get("Key");
        if (k != null) {
            Key = k.toJavaObject(String.class);
        }

        NSObject r = dictionary.get("Request");
        if (r != null) {
            setRequest(r.toJavaObject(String.class));
        }

        NSObject type = dictionary.get("Type");
        if (type != null) {
            Type = type.toJavaObject(String.class);
        }

        NSObject e = dictionary.get("Error");
        if (e != null) {
            Error = e.toJavaObject(String.class);
        }

        if (dictionary.containsKey("Value")) {
            Value = dictionary.get("Value");
        }
    }

}
