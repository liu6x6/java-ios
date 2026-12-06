package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;

import java.util.ArrayList;
import java.util.List;

public class LookupImageResponse extends ImageMountResponse {
    public NSArray imageSignature;
    public boolean imagePresent;

    public LookupImageResponse(NSDictionary dictionary) {
        super(dictionary);

        if (dictionary.containsKey("ImageSignature")) {
            imageSignature = (NSArray) dictionary.get("ImageSignature");
        }
        if (dictionary.containsKey("ImagePresent")) {
            imagePresent = ((NSNumber) dictionary.get("ImagePresent")).boolValue();
        }
    }

    public List<byte[]> getImageSignatures() {
        return new ArrayList<>();
    }
}
