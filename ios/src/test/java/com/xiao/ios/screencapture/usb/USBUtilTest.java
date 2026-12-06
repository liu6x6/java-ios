package com.xiao.ios.screencapture.usb;

import com.xiao.ios.screencapture.IosDevice2;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import javax.usb.UsbDevice;
import java.util.List;

public class USBUtilTest {

    private static Logger logger = LoggerFactory.getLogger(USBUtilTest.class);
    @Test
    public static void test_listAllDevices() throws Exception {

        USBUtil usbUtil = new USBUtil();
        List<UsbDevice> devices = usbUtil.findDevices();

        for (UsbDevice usbDevice: devices) {
            boolean isIOSdevice = usbUtil.isValidIosDevice(usbDevice);

            if (isIOSdevice) {
                logger.info("device {} is iOS device",usbDevice);

                IosDevice2 device2 = new IosDevice2(usbDevice);
                int configNum = device2.activeConfigNum(usbDevice);
                logger.info("configNum = {}",configNum);
//            boolean validated = USBUtil.isValidIosDeviceWithActiveQTConfig(usbDevice);
                device2.sendQTConfigControlRequest(usbDevice);
            } else {
                logger.info("device {} is not iOS device",usbDevice);
            }
        }

    }
}
