package com.xiao.ios.rsd.RSDCheckin;

import com.xiao.ios.lockdown.message.LockdownMessage;

public class RSDCheckinRequest extends LockdownMessage {
    public RSDCheckinRequest() {
        setRequest("RSDCheckin");
    }
}