package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;

public class QueryPersonalizationManifestResponse extends ImageMountResponse {
    public NSData imageSignature;

    public QueryPersonalizationManifestResponse(NSDictionary dictionary) {
        super(dictionary);

        if (dictionary.containsKey("ImageSignature")) {
            imageSignature = (NSData) dictionary.get("ImageSignature");
        }
    }
}