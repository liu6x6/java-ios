package com.xiao.ios.lockdown.lockdownService.imageMount;

public class PersonalizedImage {
    public String imagePath;
    public String cachePath;
    public String manifestPath;
    public byte[] signature;


    public PersonalizedImage(String imagePath, String cachePath, String manifestPath) {
        this.imagePath = imagePath;
        this.cachePath = cachePath;
        this.manifestPath = manifestPath;
    }
}
