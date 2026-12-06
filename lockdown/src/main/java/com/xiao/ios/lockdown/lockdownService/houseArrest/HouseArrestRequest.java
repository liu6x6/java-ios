package com.xiao.ios.lockdown.lockdownService.houseArrest;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.message.LockdownMessage;

class HouseArrestRequest extends LockdownMessage {
    public String command;
    public String identifier;

    public HouseArrestRequest() {
        command = "VendContainer";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("Command", command);
        d.put("Identifier", identifier);
        return d;
    }
}
