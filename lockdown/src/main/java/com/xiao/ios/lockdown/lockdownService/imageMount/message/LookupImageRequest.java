package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSDictionary;

public class LookupImageRequest extends ImageMountRequest {
    public String imageType;

    public LookupImageRequest() {
        command = "LookupImage";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("ImageType", imageType);
        return d;
    }
}
