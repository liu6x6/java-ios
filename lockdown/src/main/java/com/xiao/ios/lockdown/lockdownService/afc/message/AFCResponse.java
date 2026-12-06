package com.xiao.ios.lockdown.lockdownService.afc.message;

import com.xiao.ios.lockdown.message.LockdownMessage;

public class AFCResponse extends LockdownMessage {
    protected AFCMessage message;

    public AFCResponse(AFCMessage message) {
        this.message = message;
    }
}
