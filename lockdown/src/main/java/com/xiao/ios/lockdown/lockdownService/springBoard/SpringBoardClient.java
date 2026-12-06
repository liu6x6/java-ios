package com.xiao.ios.lockdown.lockdownService.springBoard;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class SpringBoardClient {

    private static final Logger logger = LoggerFactory.getLogger(SpringBoardClient.class);
    private static final String SERVICE_NAME = "com.apple.springboardservices";

    private final LockdownStream lockdownStream;

    SpringBoardClient(LockdownStream stream) {
        this.lockdownStream = stream;
    }

    public static SpringBoardClient create(MuxdClient muxdClient, MuxdDeviceInfos device) {
        LockdownStream stream = LockdownClient.connect(device, SERVICE_NAME,muxdClient);
        return new SpringBoardClient(stream);
    }

    public void getOrientation() throws IOException, LockdownException {
        NSDictionary request = new InterfaceOrientationRequest().getNSDictionary();
        SpringBoardServicesInterfaceOrientation orientation = SpringBoardServicesInterfaceOrientation.INTERFACE_ORIENTATION_UNKNOWN;
        lockdownStream.writePlist(request, true);
        NSDictionary response = (NSDictionary) lockdownStream.readPlist();
        NSNumber value = (NSNumber) response.get("interfaceOrientation");
        logger.info("getOrientation: {} = {}", orientation, value);
    }

    public byte[] getAppIcon(String bundleId) throws IOException, LockdownException {
        NSDictionary root = new NSDictionary();
        root.put("command", "getIconPNGData");
        root.put("bundleId", bundleId);
        lockdownStream.writePlist(root, true);
        NSDictionary dictionary = (NSDictionary) lockdownStream.readPlist();
        NSData imageData = (NSData) dictionary.get("pngData");
        return imageData.bytes();
    }

    public byte[] getWallpaper() throws IOException, LockdownException {
        NSDictionary root = new NSDictionary();
        root.put("command", "getHomeScreenWallpaperPNGData");
        lockdownStream.writePlist(root, true);
        NSDictionary dictionary = (NSDictionary) lockdownStream.readPlist();
        NSData imageData = (NSData) dictionary.get("pngData");
        return imageData.bytes();
    }
}
