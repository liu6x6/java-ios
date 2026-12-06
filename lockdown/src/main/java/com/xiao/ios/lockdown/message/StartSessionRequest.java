package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class StartSessionRequest extends LockdownMessage {
    private String hostID;
    private String systemBUID;

    public String getHostID() {
        return hostID;
    }

    public void setHostID(String hostID) {
        this.hostID = hostID;
    }

    public String getSystemBUID() {
        return systemBUID;
    }

    public void setSystemBUID(String systemBUID) {
        this.systemBUID = systemBUID;
    }

    public StartSessionRequest() {
        setRequest("StartSession");
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("HostID", hostID);
        d.put("SystemBUID", systemBUID);
        return d;
    }
}
