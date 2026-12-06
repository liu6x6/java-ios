package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.message.LockdownMessage;

public class ImageMountRequest extends LockdownMessage {
    public String command;

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = new NSDictionary();
        d.put("Command", command);
        return d;
    }
}
