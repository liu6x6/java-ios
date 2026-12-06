package com.xiao.ios.tools;

import com.dd.plist.NSArray;
import com.xiao.ios.lockdown.lockdownService.imageMount.DeveloperImage;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.QueryPersonalizationManifestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import static org.testng.Assert.*;


public class ImageMounterITCase {
    private static final Logger logger = LoggerFactory.getLogger("IdeviceimagemounterTest");
    private static String imageFolder = "/~/Desktop/libimobiledevice/developer-images/17.0";
    private static String deviceUDID = "a9fc0805538ca4d1bfa458322c112f3cb124a2d0";

    @Test
    public void test_ImageMount17() throws Exception {


        try (ImageMounter imageMounter = new ImageMounter(deviceUDID)) {
            boolean isMounted = imageMounter.isImageMounted();
            assertEquals(isMounted, true);

            boolean umountResult = imageMounter.umount("/System/Developer");
            assertEquals(umountResult, true);

            boolean isMounted2 = imageMounter.isImageMounted();
            assertEquals(isMounted2, false);

            imageMounter.mountImage(imageFolder, false);

        } catch (QueryPersonalizationManifestException e) {

            try (ImageMounter imageMounterTSS = new ImageMounter(deviceUDID)) {
                imageMounterTSS.mountImage(imageFolder, true);
            }
        }

        try (ImageMounter imageMounterCheck = new ImageMounter(deviceUDID)) {
            boolean isMounted3 = imageMounterCheck.isImageMounted();
            assertEquals(isMounted3, true);
        }
    }
}