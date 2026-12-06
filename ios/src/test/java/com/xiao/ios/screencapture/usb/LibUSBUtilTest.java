package com.xiao.ios.screencapture.usb;

import com.xiao.ios.screencapture.IosDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.util.List;

public class LibUSBUtilTest {

    private static Logger logger = LoggerFactory.getLogger(LibUSBUtilTest.class);

    @Test
    public void test_listAllDevices() throws Exception {
//        LibUSBUtil.listAllDevices();

        List<IosDevice>  iosDeviceList = LibUSBUtil.findIOSDevices();
        logger.info("get {} ios device",iosDeviceList.size());

        for (IosDevice iosDevice : iosDeviceList) {
            logger.info(iosDevice.toString());
        }

    }

    @Test
    public void test_enable() throws Exception {

        List<IosDevice>  iosDeviceList = LibUSBUtil.findIOSDevices();
        logger.info("get {} ios device",iosDeviceList.size());
        IosDevice iosDevice = iosDeviceList.get(0);

        LibUSBUtil.enableQTConfig(iosDevice);
//        iosDevice.enableQTConfig();


    }
}
