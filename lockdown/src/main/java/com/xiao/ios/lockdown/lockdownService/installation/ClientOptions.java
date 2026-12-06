package com.xiao.ios.lockdown.lockdownService.installation;

import com.dd.plist.*;

public final class ClientOptions {
    public ApplicationType applicationType;
    public NSArray bundleIDs;
    public String cfBundleIdentifier;
    public String cfBundleExecutable;
    public String packageType;

    public NSDictionary getNSDictionary() {
        NSDictionary dictionary = new NSDictionary();
        if (applicationType != null) {
            dictionary.put(Keys.APPLICATION_TYPE, applicationType.name());
        }

        if (bundleIDs != null) {
            dictionary.put(Keys.BUNDLE_IDS, bundleIDs);
        }

        if (cfBundleIdentifier != null) {
            dictionary.put(Keys.CF_BUNDLE_IDENTIFIER, cfBundleIdentifier);
        }

        if (cfBundleExecutable != null) {
            dictionary.put(Keys.CF_BUNDLE_EXECUTABLE, cfBundleExecutable);
        }

        if (packageType != null) {
            dictionary.put(Keys.PACKAGE_TYPE, packageType);
        }
        return dictionary;
    }
    public enum ApplicationType {

    }

    public static final class Keys {
        private Keys() { // Utility
        }

        public static final String APPLICATION_TYPE = "ApplicationType";
        public static final String BUNDLE_IDS = "BundleIDs";
        public static final String CF_BUNDLE_IDENTIFIER = "CFBundleIdentifier";
        public static final String CF_BUNDLE_EXECUTABLE = "CFBundleExecutable";
        public static final String PACKAGE_TYPE = "PackageType";
    }

}
