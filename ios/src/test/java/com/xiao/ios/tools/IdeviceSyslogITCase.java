package com.xiao.ios.tools;

import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.goUtils.RSDDeviceTestHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class IdeviceSyslogITCase {
    private static final Logger logger = LoggerFactory.getLogger("IdeviceSyslogTest");

    @Test
    public void test_tool() throws Exception {
        var uuid = "";
        IdeviceSyslog ideviceSyslog = new IdeviceSyslog(uuid);
//        ideviceSyslog.start();
        String logFile = "/Users/xl/Desktop/" + "testFile.log";
        File target = new File(logFile);
        if (!target.exists()) {
            logger.error("logFile {} not exist", logFile);
            target.createNewFile();
        }
        OutputStream outputStream = new FileOutputStream(target);

//        ideviceSyslog.start(outputStream);
        ideviceSyslog.start(System.out);
//        ideviceSyslog.writrToFile();
//        Thread.sleep(20*1000);
//        ideviceSyslog.stop();

    }

    @Test
    public void test_tool_std() throws Exception {

        String udid = "00008110-001209113410401E";

        IdeviceSyslog ideviceSyslog = new IdeviceSyslog(udid);
        ideviceSyslog.start(System.out);
    }

    @Test
    public void test_tool17() throws Exception {

        String udid = "00008110-001209113410401E";

        RSDDeviceTestHelper.getSharedinstance().setClient(RSDDeviceTestHelper.Client.go);
        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(udid);

        Thread.sleep(3000);

        IdeviceSyslog ideviceSyslog = new IdeviceSyslog(rsdDevice);
//        ideviceSyslog.start();
//        String logFile = "/Users/xl/Desktop/" + "testFile.log";
//        File target = new File(logFile);
//        if (!target.exists()) {
//            logger.error("logFile {} not exist", logFile);
//            target.createNewFile();
//        }
//        OutputStream outputStream = new FileOutputStream(target);

//        ideviceSyslog.start(outputStream);
        ideviceSyslog.start(System.out);
//        ideviceSyslog.writrToFile();
//        Thread.sleep(20*1000);
//        ideviceSyslog.stop();

    }
}
