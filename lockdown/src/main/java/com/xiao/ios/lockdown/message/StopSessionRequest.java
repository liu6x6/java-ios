package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class StopSessionRequest extends LockdownMessage {

    private String sessionID;

    public String getSessionID() {
        return sessionID;
    }

    public void setSessionID(String sessionID) {
        this.sessionID = sessionID;
    }

    public StopSessionRequest() {
        setRequest("StopSession");
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = new NSDictionary();
        d.put("Label", getLabel());
        d.put("SessionID", sessionID);
        d.put("Request", getRequest());
        return d;
    }
}
