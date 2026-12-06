package com.xiao.ios.lockdown.lockdownService.installation;

import com.dd.plist.NSDictionary;
import com.xiao.ios.app.App;
import com.xiao.ios.util.PlistUtils;


public class AppInfo extends App {

    public AppInfo(String bundleId, NSDictionary attributes) {
        this.bundleId = bundleId;
        this.attributes = attributes;
        updateProperty();
    }

    private String getAttributeValue(String attribute) {
        return attributes.get(attribute) != null ? PlistUtils.toDisplayString(attributes.get(attribute)) : "";
    }

    private void updateProperty() {
        if (attributes != null) {
            this.displayName = getAttributeValue("CFBundleDisplayName");
            this.bundleVersion = getAttributeValue("CFBundleVersion");
            this.bundleShortVersion = getAttributeValue("CFBundleShortVersionString");
            this.signerIdentity = getAttributeValue("SignerIdentity");
            this.applicationType = getAttributeValue("ApplicationType");
            this.path = getAttributeValue("Path");
            this.container = getAttributeValue("Container");
            this.minimumOSVersion = getAttributeValue("MinimumOSVersion");

            this.entitlements = (NSDictionary) attributes.get("Entitlements");
            this.environmentVariables = (NSDictionary) attributes.get("EnvironmentVariables");

            this.localizations = getAttributeValue("CFBundleLocalizations");

            this.name = attributes.get("CFBundleName").toString();
            this.type = attributes.get("ApplicationType").toString();


        }
    }

    public String getBundleId() {
        return bundleId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBundleVersion() {
        return bundleVersion;
    }

    public String getBundleShortVersion() {
        return bundleShortVersion;
    }
}
