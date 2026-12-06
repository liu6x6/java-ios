package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSDictionary;

public class QueryPersonalizationIdentifiersResponse extends ImageMountResponse {
    public NSDictionary personalizationIdentifiers;

    public QueryPersonalizationIdentifiersResponse(NSDictionary dictionary) {
        super(dictionary);

        if (dictionary.containsKey("PersonalizationIdentifiers")) {
            personalizationIdentifiers = (NSDictionary) dictionary.get("PersonalizationIdentifiers");
        }
    }
}
