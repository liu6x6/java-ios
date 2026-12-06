package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;

public class QueryPersonalizationManifestRequest extends ImageMountRequest {
    public String imageType;
    public NSData imageSignature;

    public QueryPersonalizationManifestRequest() {
        command = "QueryPersonalizationManifest";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("ImageType", imageType);
        d.put("PersonalizedImageType", imageType);
        d.put("ImageSignature", imageSignature);
        return d;
    }
}
