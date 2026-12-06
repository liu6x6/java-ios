package com.xiao.ios.lockdown.message;

import com.dd.plist.NSDictionary;

public class StartServiceRequest extends LockdownMessage {

    private String service;
    private byte[] escrowBag;

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public byte[] getEscrowBag() {
        return escrowBag;
    }

    public void setEscrowBag(byte[] escrowBag) {
        this.escrowBag = escrowBag;
    }

    public StartServiceRequest() {
        setRequest("StartService");
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = new NSDictionary();
        d.put("Label", getLabel());
        d.put("Request", getRequest());
        d.put("Service", service);

        if (escrowBag != null) {
            d.put("EscrowBag", escrowBag);
        }
        return d;
    }
}
