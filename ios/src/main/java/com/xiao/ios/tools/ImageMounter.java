package com.xiao.ios.tools;

import com.dd.plist.NSArray;
import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.imageMount.ImageMountLockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.NoNetworkConnectionException;
import com.xiao.ios.exceptions.QueryPersonalizationManifestException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.util.ByteUtils;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

public class ImageMounter extends BaseDeviceTool {

    private final ImageMountLockdownClient imageMountClient;

    public ImageMounter(String deviceUDID) throws DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        imageMountClient = ImageMountLockdownClient.create(device, muxdClient);
        addServiceClient(imageMountClient);
    }

    public boolean isImageMounted() throws IOException, LockdownException, DeviceScreenLockException {
        return imageMountClient.checkDevelopImageMounted();
    }

    public void mountImage(String path, boolean useTSS) throws IOException, LockdownException, NoSuchAlgorithmException, QueryPersonalizationManifestException, NoNetworkConnectionException, DeviceScreenLockException {
        imageMountClient.mountImage(path, useTSS);
    }

    public NSArray copyDevice() throws IOException, LockdownException {
        return imageMountClient.copyDevice();
    }

    public boolean umount(String mountPath) throws IOException, LockdownException {
        return imageMountClient.umountImage(mountPath);
    }

    public List<NSDictionary> list() throws IOException, LockdownException {
        NSArray images = imageMountClient.copyDevice();
        List<NSDictionary> list = new ArrayList<>();
        for (Object object : images.getArray()) {
            NSDictionary image = (NSDictionary) object;
            NSData signature = (NSData) image.get("ImageSignature");
            if (signature != null) {
                String hexString = ByteUtils.toHexString(signature.bytes());
                image.put("ImageSignature",hexString);
            }
            list.add(image);
        }
        logger.info(list.stream().map(NSDictionary::toXMLPropertyList).toList().toString());

        return list;
    }
}
