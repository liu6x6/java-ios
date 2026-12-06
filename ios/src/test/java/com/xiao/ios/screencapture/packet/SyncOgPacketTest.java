package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.packet.syncPacket.SyncOgPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncOgPacketTest extends PacketBaseTest {
    private static Logger logger = LoggerFactory.getLogger(SyncOgPacketTest.class);

    @Test
    public void testSyncCvrpPacket() throws Exception {
        byte[] data = loadfromName("og-request");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncOgPacket packet = SyncOgPacket.NewSyncOgPacketFromBytes(data);

        Assert.assertEquals(0x7fba35425ff0L,packet.clockRef);
        Assert.assertEquals(0x102d32f30L, packet.CorrelationID);

        Assert.assertEquals("SYNC_OG{ClockRef:7fba35425ff0, CorrelationID:102d32f30, Unknown:1}", packet.toString());
        logger.debug("{}",packet);
        testSerializationOfReply(packet);

    }

    public void testSerializationOfReply(SyncOgPacket clock) {
        long CFTypeID = 0x00007FA66CE20CB0L;

        byte[] replyBytes = clock.newReply();
        byte[] expectedReplyBytes = loadfromName("og-reply");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }

}
