package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.screenshot.ScreenshotClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Base64;

public class Idevicescreenshot extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(Idevicescreenshot.class);

    public Idevicescreenshot(String deviceUDID) {
        super(deviceUDID);
        prepareDevice();
    }

    public byte[] takeScreenshot() {
        try (ScreenshotClient screenshotClient = ScreenshotClient.create(
                device,
                MuxdDeviceClientFactory.create(device.getUDID(), "Idevicescreenshot"))) {

            screenshotClient.startHandshake();
            byte[] imageData = screenshotClient.takeScreenshot();
            assert imageData.length > 0;
            return imageData;
        } catch (Exception e) {
            logger.error(String.valueOf(e));
            return new byte[0];
        }
    }

    public String takeScreenshotByBase64() {
        byte[] data = takeScreenshot();
        return Base64.getEncoder().encodeToString(data);
    }
}
