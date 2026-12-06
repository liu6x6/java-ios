package com.xiao.ios.tools;

import org.testng.annotations.Test;

public class IdeviceListenerITCase {

    @Test
    public void  test_tool() throws Exception {
        IdeviceListener ideviceListener = new IdeviceListener();
        ideviceListener.startDeviceListen();


//        ideviceListener.stopDeviceListen();
    }

    @Test
    public void test_deviceListener() throws Exception {

         IosDeviceEventListenerService.getConnectedDevices();

         Thread.sleep(200 * 1000);

    }

}