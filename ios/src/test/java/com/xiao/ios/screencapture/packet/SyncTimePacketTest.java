package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.coreMedia.CMTime;
import com.xiao.ios.screencapture.packet.syncPacket.SyncTimePacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncTimePacketTest extends PacketBaseTest {
    private static Logger logger = LoggerFactory.getLogger(SyncTimePacketTest.class);

    @Test
    public void SyncSkewPacket() throws Exception {
        byte[] data = loadfromName("time-request1");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncTimePacket packet = SyncTimePacket.NewSyncTimePacketFromBytes(data);

        Assert.assertEquals(0x7fa67cc17980L,packet.clockRef);
        Assert.assertEquals(0x113223d50L, packet.CorrelationID);

        Assert.assertEquals("SYNC_TIME{ClockRef:7fa67cc17980, CorrelationID:113223d50}", packet.toString());
        logger.debug("{}",packet);
        testSerializationOfReply(packet);

    }

    public void testSerializationOfReply(SyncTimePacket clock) {

        CMTime time = new CMTime(0x0000BA62C442E1E1L,0x3B9ACA00, Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED,0);

        byte[] replyBytes = clock.newReply(time);
        byte[] expectedReplyBytes = loadfromName("time-reply1");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }
}
