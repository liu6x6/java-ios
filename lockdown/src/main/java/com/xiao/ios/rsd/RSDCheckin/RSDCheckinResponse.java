package com.xiao.ios.rsd.RSDCheckin;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.message.LockdownResponse;

public class RSDCheckinResponse extends LockdownResponse<NSDictionary> {
    public static final String REQUEST1 = "RSDCheckin";
    public static final String REQUEST2 = "StartService";
    private String requestName;

    public String getRequestName() {
        return requestName;
    }

    public RSDCheckinResponse(NSDictionary dictionary) {
        super(dictionary);

        NSObject re = dictionary.get("Request");
        if (re != null) {
            this.requestName = re.toJavaObject(String.class);
        }
    }
}