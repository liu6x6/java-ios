package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;
import com.xiao.ios.usbmuxd.MuxdInfo;

public class LockdownMessage {

    private String label = MuxdInfo.LockdownMessage.LABEL;
    private String request;

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getRequest() {
        return request;
    }

    public void setRequest(String request) {
        this.request = request;
    }

    public NSDictionary getNSDictionary() {
        NSDictionary d = new NSDictionary();
        d.put("Label", label);
        d.put("ProtocolVersion", MuxdInfo.LockdownMessage.PROTOCOL_VERSION);
        d.put("Request", request);
        return d;
    }
}
