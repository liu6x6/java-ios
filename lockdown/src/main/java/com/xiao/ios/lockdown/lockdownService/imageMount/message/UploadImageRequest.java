package com.xiao.ios.lockdown.lockdownService.imageMount.message;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;

public class UploadImageRequest extends ImageMountRequest {

    private NSData imageSignature;
    private String imageType;
    private long imageSize;

    public void setImageSignature(NSData imageSignature) {
        this.imageSignature = imageSignature;
    }

    public void setImageType(String imageType) {
        this.imageType = imageType;
    }

    public void setImageSize(long imageSize) {
        this.imageSize = imageSize;
    }

    public UploadImageRequest() {
        command = "ReceiveBytes";
    }

    @Override
    public NSDictionary getNSDictionary() {
        NSDictionary d = super.getNSDictionary();
        d.put("ImageSignature", imageSignature);
        d.put("ImageType", imageType);
        d.put("ImageSize", imageSize);
        return d;
    }
}