package com.xiao.ios.lockdown.lockdownService.installation.message;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSString;

public class UpgradeRequest extends InstallationProxyRequest {
    public NSString packagePath;

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();

        d.put("PackagePath", packagePath);

        return d;
    }
}