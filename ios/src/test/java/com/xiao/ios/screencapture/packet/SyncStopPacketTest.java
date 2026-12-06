package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.packet.syncPacket.SyncStopPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncStopPacketTest extends PacketBaseTest {
    private static Logger logger = LoggerFactory.getLogger(SyncStopPacketTest.class);

    @Test
    public void SyncSkewPacket() throws Exception {
        byte[] data = loadfromName("stop-request");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncStopPacket packet = SyncStopPacket.NewSyncStopPacketFromBytes(data);

        Assert.assertEquals(0x7fba35425ff0L,packet.clockRef);
        Assert.assertEquals(0x102fd4910L, packet.CorrelationID);

        Assert.assertEquals("SYNC_STOP{ClockRef:7fba35425ff0, CorrelationID:102fd4910}", packet.toString());
        logger.debug("{}",packet);
        testSerializationOfReply(packet);

    }

    public void testSerializationOfReply(SyncStopPacket clock) {

        byte[] replyBytes = clock.newReply();
        byte[] expectedReplyBytes = loadfromName("stop-reply");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }
}
