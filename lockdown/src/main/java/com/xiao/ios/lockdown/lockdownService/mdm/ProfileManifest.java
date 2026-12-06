package com.xiao.ios.lockdown.lockdownService.mdm;


public class ProfileManifest {

    public String getDescription() {
        return Description;
    }

    public void setDescription(String description) {
        Description = description;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    private String Description;

    private boolean isActive;
}