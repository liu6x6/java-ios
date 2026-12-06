package com.xiao.ios.lockdown.lockdownService.houseArrest;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.message.LockdownResponse;

public class HouseArrestResponse extends LockdownResponse {
    public String status;

    public HouseArrestResponse(NSDictionary dictionary) {
        super(dictionary);

        NSObject status1 = dictionary.get("Status");
        if (status1 != null) {
            this.status = status1.toJavaObject(String.class);
        }
    }
}
