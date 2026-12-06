package com.xiao.ios.lockdown.lockdownService.imageMount;

import java.io.File;

public class DeveloperImage {
    public String imagePath;
    public String signaturePath;

    private static final String IMAGE_NAME = "DeveloperDiskImage.dmg";
    private static final String IMAGE_SIGNATURE_NAME = IMAGE_NAME + ".signature";


    public DeveloperImage(String imageFolder) throws ImageMountException {
        File folder = new File(imageFolder);
        if (folder.exists()) {
            this.imagePath = folder + File.separator + IMAGE_NAME;
            this.signaturePath = folder + File.separator + IMAGE_SIGNATURE_NAME;
        } else {
            throw new ImageMountException("imageFolder " + imageFolder + " not exist!");
        }
    }

    public DeveloperImage(String imagePath, String signaturePath) {
        this.imagePath = imagePath;
        this.signaturePath = signaturePath;
    }
}
