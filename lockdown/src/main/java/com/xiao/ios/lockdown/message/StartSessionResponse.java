package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;

public class StartSessionResponse extends LockdownResponse<NSDictionary> {

    private boolean enableSessionSSL;
    private String sessionID;

    public boolean isEnableSessionSSL() {
        return enableSessionSSL;
    }

    public String getSessionID() {
        return sessionID;
    }

    public StartSessionResponse(NSDictionary dictionary) {
        super(dictionary);
        NSObject enableSession = dictionary.get("EnableSessionSSL");
        if (enableSession != null) {
            this.enableSessionSSL = ((NSNumber) enableSession).boolValue();
        }
        NSObject s = dictionary.get("SessionID");
        if (s != null) {
            this.sessionID = s.toJavaObject(String.class);
        }
    }
}
