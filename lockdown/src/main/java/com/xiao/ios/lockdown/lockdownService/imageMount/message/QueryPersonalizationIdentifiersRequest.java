package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSDictionary;

public class QueryPersonalizationIdentifiersRequest extends ImageMountRequest {

    public QueryPersonalizationIdentifiersRequest() {
        command = "QueryPersonalizationIdentifiers";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("PersonalizedImageType", "DeveloperDiskImage");
        return d;
    }
}
