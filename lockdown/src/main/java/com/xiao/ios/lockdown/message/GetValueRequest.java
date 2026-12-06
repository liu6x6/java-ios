package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class GetValueRequest extends LockdownMessage {

    private String domain;
    private String key;

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public GetValueRequest() {
        super();
        setRequest("GetValue");
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        if (domain != null) {
            d.put("Domain", domain);
        }
        d.put("Key", key);
        return d;
    }
}
