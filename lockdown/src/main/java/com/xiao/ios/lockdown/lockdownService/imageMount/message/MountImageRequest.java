package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;

public class MountImageRequest extends ImageMountRequest {
    public String imagePath;
    public NSData imageSignature;
    public String imageType;
    public NSData imageTrustCache;

    public MountImageRequest() {
        this.command = "MountImage";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("ImagePath", imagePath);
        d.put("ImageSignature", imageSignature);
        d.put("ImageType", imageType);
        if (imageTrustCache != null) {
            d.put("ImageTrustCache", imageTrustCache);
        }
        return d;
    }
}