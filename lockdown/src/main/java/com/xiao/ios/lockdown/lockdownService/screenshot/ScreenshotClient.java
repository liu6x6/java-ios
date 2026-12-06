package com.xiao.ios.lockdown.lockdownService.screenshot;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class ScreenshotClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(ScreenshotClient.class);
    private static final String SERVICE_NAME = "com.apple.mobile.screenshotr";

    private ScreenshotClient(LockdownStream lockdownStream) {
        super(lockdownStream);
    }

    public static ScreenshotClient create(MuxdDeviceInfos device, MuxdClient muxdClient) {
        LockdownStream lockdownStream = LockdownClient.connect(device, SERVICE_NAME,muxdClient);
        return new ScreenshotClient(lockdownStream);
    }

    public void startHandshake() throws IOException, LockdownException {
        boolean response = sendVersionExchange();
        logger.info("startHandshake response: {}", response);
    }

    private boolean sendVersionExchange() throws IOException, LockdownException {
        NSArray request = new NSArray(
                new NSString("DLMessageVersionExchange"),
                new NSString("DLVersionsOk"),
                new NSNumber(400));
        getLockdownStream().writePlist(request, true);
        NSArray response = (NSArray) getLockdownStream().readPlist();
        String responseData = response.getArray()[0].toString();
        if (responseData.equalsIgnoreCase("DLMessageDeviceReady")){
            return true;
        } else {
            response = (NSArray) getLockdownStream().readPlist();
            var responseString = response.getArray()[0].toString();
            return responseString.equalsIgnoreCase("DLMessageDeviceReady");
        }

    }

    public byte[] takeScreenshot() throws IOException, LockdownException {
        NSDictionary requestBody = new NSDictionary();
        requestBody.put("MessageType", "ScreenShotRequest");
        NSArray request = new NSArray( new NSString("DLMessageProcessMessage"), requestBody);
        getLockdownStream().writePlist(request, true);
        NSArray response = (NSArray)getLockdownStream().readPlist();
        NSDictionary responseBody = (NSDictionary)(response.getArray()[1]);
        NSData imageData = (NSData)responseBody.get("ScreenShotData");
        return imageData.bytes();
    }
}
