package com.xiao.ios.screencapture.packet;

import org.testng.Assert;
import org.testng.annotations.Test;

public class AsyncSratPacketTest extends PacketBaseTest {

    @Test
    public void test() throws Exception {
        byte[] data = loadfromName("asyn-srat");

        AsyncSratPacket sratPacket = AsyncSratPacket.NewAsynSratPacketFromBytes(data);
        Assert.assertEquals(0x11123bc18L, sratPacket.clockRef);

        Assert.assertEquals(1, sratPacket.Rate1);
        Assert.assertEquals(1f, sratPacket.Rate2);

        Assert.assertEquals(1000000000, sratPacket.time.CMTimeScale);
//        Assert.assertEquals( "ASYN_SRAT{ClockRef:11123bc18, Rate1:1.000000, Rate2:1.000000, Time:CMTime{1570648854000190667/1000000000, flags:KCMTimeFlagsHasBeenRounded, epoch:0}}", sratPacket.toString());

    }
}
