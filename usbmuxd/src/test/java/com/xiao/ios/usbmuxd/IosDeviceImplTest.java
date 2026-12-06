package com.xiao.ios.usbmuxd;

import com.xiao.ios.usbmuxd.muxdMessage.AttachedMessage;
import com.xiao.ios.usbmuxd.muxdMessage.DeviceProperties;
import org.testng.Assert;
import org.testng.annotations.Test;

public class IosDeviceImplTest {


    @Test
    public void testMuxdDeviceImpl() {


        AttachedMessage message = new AttachedMessage();
        message.properties = new DeviceProperties();
        message.properties.SerialNumber = "123456789012345678901234";
        message.properties.DeviceID = 123;
        message.properties.ConnectionType = "USB";

        MuxdDeviceInfos device = new MuxdDeviceInfos(message);

        Assert.assertEquals(device.getUDID(), "12345678-9012345678901234");
        Assert.assertEquals(device.getDeviceID(),123);
        Assert.assertEquals(device.getConnectionType(), ConnectionType.USB);

    }

    @Test
    public void testPatchUdid() {
        String testString = "123456789012345678901234";
        String result = MuxdDeviceInfos.patchUdid(testString);

        Assert.assertTrue(result.contains("-"));
    }
}
