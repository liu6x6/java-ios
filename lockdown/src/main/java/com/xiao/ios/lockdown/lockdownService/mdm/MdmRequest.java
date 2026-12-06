package com.xiao.ios.lockdown.lockdownService.mdm;

import com.dd.plist.NSDictionary;

public class MdmRequest {
    public String requestType;

    public String getRequestType() {
        return requestType;
    }

    public void setRequestType(String requestType) {
        this.requestType = requestType;
    }

    public NSDictionary toNSDictionary() {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("requestType",requestType);
        return dictionary;
    }
}
