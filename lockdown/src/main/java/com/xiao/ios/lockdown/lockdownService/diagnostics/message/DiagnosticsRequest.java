package com.xiao.ios.lockdown.lockdownService.diagnostics.message;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.message.LockdownMessage;

public class DiagnosticsRequest extends LockdownMessage {

    public String requestTpe = "Restart";
    public String entryName = "";
    public String entryClass = "";

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary root =  new NSDictionary();
        root.put("Request",requestTpe);
        if (requestTpe.equalsIgnoreCase("Restart")){
            root.put("WaitForDisconnect",1);
        }
        return root;
    }
}
