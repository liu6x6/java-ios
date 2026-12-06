package com.xiao.ios.screencapture.packet;

import org.testng.Assert;
import org.testng.annotations.Test;

public class AsyncTbasPacketTest extends PacketBaseTest {

    @Test
    public void test() throws Exception {
        byte[] data = loadfromName("asyn-tbas");

        AsyncTbasPacket packet = AsyncTbasPacket.NewAsynTbasPacketFromBytes(data);
        Assert.assertEquals(0x11123bc18L, packet.clockRef);
        Assert.assertEquals(0x1024490c0L, packet.SomeOtherRef);

        Assert.assertEquals("ASYN_TBAS{ClockRef:11123bc18, UnknownRef:1024490c0}", packet.toString());

    }

}
