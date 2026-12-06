package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.message.LockdownResponse;

public class ImageMountResponse extends LockdownResponse {
    public String detailedError;
    public String status;

    public ImageMountResponse(NSDictionary dictionary) {
        super(dictionary);
        NSObject d = dictionary.get("DetailedError");
        if (d != null) {
            detailedError = d.toJavaObject(String.class);
        }

        NSObject s = dictionary.get("Status");
        if (s != null) {
            status = s.toJavaObject(String.class);
        }
    }

}
