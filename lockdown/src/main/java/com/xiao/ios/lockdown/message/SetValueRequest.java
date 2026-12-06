package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class SetValueRequest<T> extends LockdownMessage {

    private String domain;
    private String key;
    private T value;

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

    public T getValue() {
        return value;
    }

    public void setValue(T value) {
        this.value = value;
    }

    public SetValueRequest() {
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
        d.put("Key", key);
        d.put("Value", value);
        return d;
    }
}
