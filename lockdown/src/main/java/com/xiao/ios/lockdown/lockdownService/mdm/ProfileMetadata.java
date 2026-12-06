package com.xiao.ios.lockdown.lockdownService.mdm;

public class ProfileMetadata {
    private String payloadDisplayName;
    private boolean payloadRemovalDisallowed;
    private String payloadUUID;
    private int payloadVersion;

    public String getPayloadDisplayName() {
        return payloadDisplayName;
    }

    public void setPayloadDisplayName(String payloadDisplayName) {
        this.payloadDisplayName = payloadDisplayName;
    }

    public boolean isPayloadRemovalDisallowed() {
        return payloadRemovalDisallowed;
    }

    public void setPayloadRemovalDisallowed(boolean payloadRemovalDisallowed) {
        this.payloadRemovalDisallowed = payloadRemovalDisallowed;
    }

    public String getPayloadUUID() {
        return payloadUUID;
    }

    public void setPayloadUUID(String payloadUUID) {
        this.payloadUUID = payloadUUID;
    }

    public int getPayloadVersion() {
        return payloadVersion;
    }

    public void setPayloadVersion(int payloadVersion) {
        this.payloadVersion = payloadVersion;
    }

}
