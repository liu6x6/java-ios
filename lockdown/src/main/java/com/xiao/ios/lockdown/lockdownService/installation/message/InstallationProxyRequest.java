package com.xiao.ios.lockdown.lockdownService.installation.message;


import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.installation.ClientOptions;
import com.xiao.ios.lockdown.message.LockdownMessage;

public class InstallationProxyRequest extends LockdownMessage {
    public String command;
    public ClientOptions clientOptions = new ClientOptions();

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("Command", command);
        NSDictionary dd = clientOptions.getNSDictionary();
        if (dd.allKeys().length > 0) {
            d.put("ClientOptions", clientOptions.getNSDictionary());
        }
        return d;
    }
}

