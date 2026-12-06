package com.xiao.ios.lockdown.lockdownService.installation.message;

import com.dd.plist.NSDictionary;

public class InstallRequest extends InstallationProxyRequest {
    public String packagePath;

    public InstallRequest() {
        super();
        command = "Install";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("Command", command);
        d.put("PackagePath", packagePath);
        NSDictionary dd = clientOptions.getNSDictionary();
        if (dd.allKeys().length > 0) {
            d.put("ClientOptions", dd);
        }
        return d;
    }
}