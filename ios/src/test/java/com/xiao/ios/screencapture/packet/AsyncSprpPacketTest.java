package com.xiao.ios.screencapture.packet;

import org.testng.Assert;
import org.testng.annotations.Test;

public class AsyncSprpPacketTest extends PacketBaseTest {

    @Test
    public void test() throws Exception {
        byte[] data = loadfromName("asyn-sprp");
//        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        AsyncSprpPacket sprpPacket = AsyncSprpPacket.NewAsynSprpPacketFromBytes(data);
        Assert.assertEquals(0x11123bc18L, sprpPacket.clockRef);

        Assert.assertEquals("ObeyEmptyMediaMarkers", sprpPacket.Property.key);
        Assert.assertEquals( true, (boolean) sprpPacket.Property.value);
//        Assert.assertEquals( "ASYN_SPRP{ClockRef:11123bc18, Property:{ObeyEmptyMediaMarkers:%!s(bool=true)}}", sprpPacket.toString());

    }
}
