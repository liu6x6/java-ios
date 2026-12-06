package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdevicedevmodectlITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdevicedevmodectlTest");

    @Test
    public void  test_haspasscode() throws Exception {
        String udid = "00008110-00160D460A32801E";
        Idevicedevmodectl idevicedevmodectl = new Idevicedevmodectl(udid);
        Boolean status = idevicedevmodectl.getStatus();
        if(status) {
            throw new Exception("the dev mode for target device is already enabled");
        }
        Boolean failed = false;
        try {
            idevicedevmodectl.enable();
        } catch (Exception e) {
            failed = true;
            if (e.getMessage().contains("passcode")) {
                logger.info("enable dev mode failed because device has a passcode");
            } else {
                throw new Exception("enable dev mode failed with other reasons");
            }
        }
        if(!failed) {
            throw new Exception("the target device should has a passcode set to test with this case");
        }
    }


    @Test
    public void  test_successflow() throws Exception {
        String udid = "00008110-00160D460A32801E";
        Idevicedevmodectl idevicedevmodectl = new Idevicedevmodectl(udid);
        Boolean status = idevicedevmodectl.getStatus();
        if(status) {
            throw new Exception("the dev mode for target device is already enabled");
        }
        Boolean failed = false;
        try {
            idevicedevmodectl.enable();

            //wait the device to reboot and accept system dialog
            Thread.sleep(40*1000);
            idevicedevmodectl = new Idevicedevmodectl(udid);
            idevicedevmodectl.enable2();
        } catch (Exception e) {
            if (e.getMessage().contains("passcode")) {
                throw new Exception("enable dev mode failed because device has a passcode");
            } else {
                throw new Exception("enable dev mode failed with other reasons");
            }
        }

        status = idevicedevmodectl.getStatus();
        if(!status) {
            throw new Exception("enable dev mode failed");
        }
    }
}
