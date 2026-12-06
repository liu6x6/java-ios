package com.xiao.ios.lockdown.lockdownService.installation;

import com.xiao.ios.lockdown.lockdownService.installation.message.InstallationProxyRequest;

public class LookupRequest extends InstallationProxyRequest {

    public LookupRequest() {
        command = "Lookup";
    }

}
