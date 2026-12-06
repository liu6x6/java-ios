package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class QueryTypeMessage extends LockdownMessage {

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = new NSDictionary();
        d.put("Request", "QueryType");
        d.put("Label", getLabel());
        return d;
    }
}
