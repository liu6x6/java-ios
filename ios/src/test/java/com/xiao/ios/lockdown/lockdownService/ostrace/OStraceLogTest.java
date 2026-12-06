package com.xiao.ios.lockdown.lockdownService.ostrace;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.goUtils.RSDDeviceTestHelper;
import com.xiao.ios.tools.OStraceLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class OStraceLogTest {
    private static final Logger logger = LoggerFactory.getLogger(OStraceLogTest.class);

    @Test
    public void test_getPid_16() throws IOException, DeviceScreenLockException, LockdownException {
        var deviceId = "00008101-000D58161E03001E";
        try (OStraceLog oStraceLog = new OStraceLog(deviceId)) {
            List list = oStraceLog.getPidList();
            logger.info("{}",list);

        }
    }


    @Test
    public void test_16_log1() throws IOException, DeviceScreenLockException, LockdownException {
        var deviceId = "00008101-000D58161E03001E";
        try (OStraceLog oStraceLog = new OStraceLog(deviceId)) {

            oStraceLog.syslog();
        }
    }

    @Test
    public void test_16_log2() throws IOException, DeviceScreenLockException, LockdownException {
        var deviceId = "00008101-000D58161E03001E";
        try (OStraceLog oStraceLog = new OStraceLog(deviceId)) {


            oStraceLog.start(new OutputStream() {
                @Override
                public void write(int b) { // ignore
                }

                @Override
                public void write(byte[] b, int off, int len) {
                    logger.debug(new String(b, StandardCharsets.UTF_8));
                }
            });
        }
    }

    @Test
    public void test_getPid_18() throws Exception {
        var deviceId = "00008140-000C5C3C1EBB001C";

        RsdDevice rsdDevice = prepareRSD(deviceId);

        try (OStraceLog oStraceLog = new OStraceLog(rsdDevice)) {
            List list = oStraceLog.getPidList();
            logger.info("{}",list);
        }
    }

    @Test
    public void test_18_std() throws  Exception  {
        var deviceId = "00008140-000C5C3C1EBB001C";

        RsdDevice rsdDevice = prepareRSD(deviceId);
        try (OStraceLog oStraceLog = new OStraceLog(rsdDevice)) {
            oStraceLog.syslog();
        }
    }

    @Test
    public void test_18_logFile() throws Exception  {
        var deviceId = "00008140-000C5C3C1EBB001C";
        var fileName = "/Users/xiao/Desktop/test111111.log";
        var file = new File(fileName);

        if (!file.exists()) {
            file.createNewFile();
        }

        RsdDevice rsdDevice = prepareRSD(deviceId);
        try (OStraceLog oStraceLog = new OStraceLog(rsdDevice)) {
            oStraceLog.startWithFile(fileName);
        }
    }


    @Test
    public void test_18() throws  Exception  {
        var deviceId = "00008140-000C5C3C1EBB001C";

        RsdDevice rsdDevice = prepareRSD(deviceId);
        try (OStraceLog oStraceLog = new OStraceLog(rsdDevice)) {

            oStraceLog.start(new OutputStream() {
                @Override
                public void write(int b) { // ignore
                }

                @Override
                public void write(byte[] b, int off, int len) {
                    logger.error(new String(b, StandardCharsets.UTF_8));
                }
            });
        }
    }

    private RsdDevice prepareRSD(String deviceId) throws Exception {
        RSDDeviceTestHelper.getSharedinstance().setClient(RSDDeviceTestHelper.Client.go);
        RsdDevice rsdDevice =  RSDDeviceTestHelper.prepareRSDDevice(deviceId);

        Thread.sleep(1000);
        return rsdDevice;
    }
}
