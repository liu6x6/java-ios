package com.xiao.ios.lockdown.lockdownService.installation.message;

import com.dd.plist.NSDictionary;

public class UninstallRequest extends InstallationProxyRequest {
    public String applicationIdentifier;

    public UninstallRequest() {
        super();
        command = "Uninstall";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("ApplicationIdentifier", applicationIdentifier);

        return d;
    }

}
