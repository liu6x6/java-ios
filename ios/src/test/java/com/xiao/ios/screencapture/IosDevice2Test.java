package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.usb.USBUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

import javax.usb.UsbDevice;
import java.util.List;

public class IosDevice2Test {

    private static final Logger logger = LoggerFactory.getLogger(IosDevice2Test.class);


    @Test
    public void correct24CharacterSerialTest() {
        String udid = "00008110-001209113410401E";
        String udid1 = "00008110001209113410401E";

        String res1 = IosDevice.correct24CharacterSerial(udid1);
        Assert.assertEquals(res1,udid);

        String res2 = IosDevice.correct24CharacterSerial(udid);
        Assert.assertEquals(res2,udid);
    }

    @Test
    public void validateUdidTest() throws QuickTimeException {
        String udid = "00008101-001379212EE9003A";
        String res1 = IosDevice.validateUdid(udid);
        logger.info(res1);
        Assert.assertFalse(res1.contains("-"));
    }


    @Test
    public void test_findIOSDevices() throws Exception {
        List<UsbDevice> usbDeviceList = USBUtil.shareInstance().findUSBIOSDevices();

        Assert.assertFalse(usbDeviceList.isEmpty());

        UsbDevice usbDevice = usbDeviceList.get(0);

        IosDevice2 iosDevice = new IosDevice2(usbDevice);

        logger.info("iOSDevice = {} ",iosDevice);
        Assert.assertNotNull(iosDevice);

        iosDevice.enableQTConfig();

        iosDevice.disableQTConfig();


    }
}
