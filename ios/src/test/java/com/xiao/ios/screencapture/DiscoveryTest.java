package com.xiao.ios.screencapture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.Map;

public class DiscoveryTest {

    private  String iphoneXrXsStyleSerial = "xxxxxxxxxxxxxxxxxxxxxxxx";
    private static String iphoneXrXsStyleUdid = "xxxxxxxx-xxxxxxxxxxxxxxxx";
    private static String regularSerial = "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx";
    private byte[] endzeros = new byte[] {0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};


    private static Logger logger = LoggerFactory.getLogger(DiscoveryTest.class);
    @BeforeMethod
    public void setUp() {
        String zeros = new String(endzeros);

        logger.debug(zeros);
        iphoneXrXsStyleSerial = iphoneXrXsStyleSerial + zeros;

    }

    @Test
    public void TestSerialConvertedToCorrectUdid() throws Exception {
        IosDevice XrXSStyleDevice = new IosDevice(iphoneXrXsStyleSerial);
        IosDevice regularDevice = new IosDevice( regularSerial);
        IosDevice[] iosDevices = new IosDevice[] {XrXSStyleDevice, regularDevice};
        Map<Integer,Map<String,String>> details = IosDevice.printDeviceDetails(iosDevices);
        Assert.assertEquals( 2, details.entrySet().size());

        Assert.assertEquals( details.get(0).get("udid"),iphoneXrXsStyleUdid);
        Assert.assertEquals(  regularSerial, details.get(1).get("udid"));
    }

    @Test(expectedExceptions = QuickTimeException.class)
    public void  TestValidateUdid() throws Exception {
        String serial  = IosDevice.validateUdid(iphoneXrXsStyleUdid);

        Assert.assertEquals( 40, serial.length());
        Assert.assertEquals(  iphoneXrXsStyleSerial, serial);

        serial = IosDevice.validateUdid(regularSerial);

        Assert.assertEquals( regularSerial, serial);

        IosDevice.validateUdid(regularSerial + "toolong"); //error

        var allx = iphoneXrXsStyleUdid.replace("-","x");
        IosDevice.validateUdid(allx);

    }


}
