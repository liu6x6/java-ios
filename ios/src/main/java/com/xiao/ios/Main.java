package com.xiao.ios;

import com.xiao.ios.usbmuxd.MuxdDeviceInfos;

public class Main {

    public static void main(String[] args) throws Exception {
        MuxdDeviceInfos testDevice = IosDeviceManager.shareInstance().getDevice();
        String deviceUDID = testDevice.getUDID();
        String baseLocation = "developer image folder";
        String developerImagesPath = baseLocation + "/developer-images" + "/17.4";
        IosDeviceManager.shareInstance().mountDeveloperImage(deviceUDID, developerImagesPath);
    }
}
