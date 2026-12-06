package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class RemoveValueRequest extends LockdownMessage {

    private String domain;
    private String key;
    private String value;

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

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public RemoveValueRequest() {
        super();
        setRequest("SetValue");
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        if (domain != null) {
            d.put("Domain", domain);
        }
        if (getLabel() != null) {
            d.put("Label", getLabel());
        }
        if (key != null ){
            d.put("Key", key);
        }
        d.put("Value", value);
        return d;
    }

}
