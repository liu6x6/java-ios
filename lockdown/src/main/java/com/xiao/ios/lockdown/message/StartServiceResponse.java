package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;

public class StartServiceResponse extends LockdownResponse<NSDictionary> {

    private int port;
    private final String service;
    private boolean enableServiceSSL;

    public int getPort() {
        return port;
    }

    public String getService() {
        return service;
    }

    public boolean isEnableServiceSSL() {
        return enableServiceSSL;
    }

    public StartServiceResponse(NSDictionary dictionary) {
        super(dictionary);
        NSObject p = dictionary.get("Port");
        if (p != null) {
            port = ((NSNumber) p).intValue();
        }
        service = (dictionary.get("Service")).toJavaObject(String.class);
        Object enableServiceSSLValue = dictionary.get("EnableServiceSSL");
        if (enableServiceSSLValue != null) {
            enableServiceSSL = ((NSNumber) enableServiceSSLValue).boolValue();
        }
    }
}
