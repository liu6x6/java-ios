package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.packet.syncPacket.SyncSkewPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncSkewPacketTest extends PacketBaseTest {

    private static Logger logger = LoggerFactory.getLogger(SyncSkewPacketTest.class);

    @Test
    public void SyncSkewPacket() throws Exception {
        byte[] data = loadfromName("skew-request");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncSkewPacket packet = SyncSkewPacket.NewSyncSkewPacketFromBytes(data);

        Assert.assertEquals(0x7fba35425ff0L,packet.clockRef);
        Assert.assertEquals(0x102fdb960L, packet.CorrelationID);

        Assert.assertEquals("SYNC_SKEW{ClockRef:7fba35425ff0, CorrelationID:102fdb960}", packet.toString());
        logger.debug("{}",packet);
        testSerializationOfReply(packet);

    }

    public void testSerializationOfReply(SyncSkewPacket clock) {

        byte[] replyBytes = clock.newReply(48000d);
        byte[] expectedReplyBytes = loadfromName("skew-reply");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }

}
