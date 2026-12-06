package com.xiao.ios.lockdown.lockdownService.mdm;

import java.util.Collection;
import java.util.Map;

public class ProfileListResponse {
    public Collection<String> getOrderedIdentifiers() {
        return orderedIdentifiers;
    }

    public void setOrderedIdentifiers(Collection<String> orderedIdentifiers) {
        this.orderedIdentifiers = orderedIdentifiers;
    }

    public Map<String, ProfileManifest> getProfileManifest() {
        return profileManifest;
    }

    public void setProfileManifest(Map<String, ProfileManifest> profileManifest) {
        this.profileManifest = profileManifest;
    }

    public Map<String, ProfileMetadata> getProfileMetadata() {
        return profileMetadata;
    }

    public void setProfileMetadata(Map<String, ProfileMetadata> profileMetadata) {
        this.profileMetadata = profileMetadata;
    }

    private  Collection<String> orderedIdentifiers;

    private Map<String,ProfileManifest> profileManifest;

    private Map<String, ProfileMetadata> profileMetadata;
}
