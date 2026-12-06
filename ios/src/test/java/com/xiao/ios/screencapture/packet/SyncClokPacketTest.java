package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.packet.syncPacket.SyncClokPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncClokPacketTest extends PacketBaseTest {

    private static Logger logger = LoggerFactory.getLogger(SyncClokPacketTest.class);
    @Test
    public void testSyncAfmtPacket() throws Exception {
        byte[] data = loadfromName("clok-request");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncClokPacket packet = SyncClokPacket.NewSyncClokPacketFromBytes(data);
        Assert.assertEquals(0x7fa66cd10250L,packet.clockRef);
        Assert.assertEquals(0x113584970L, packet.CorrelationID);

        Assert.assertEquals("SYNC_CLOK{ClockRef:7fa66cd10250, CorrelationID:113584970}", packet.toString());


        logger.debug("{}",packet);
        testSerializationReply(packet);

    }

     public void testSerializationReply(SyncClokPacket clock) {
         long CFTypeID = 0x00007FA67CC17980L;

         byte[] replyBytes = clock.newReply(CFTypeID);
        byte[] expectedReplyBytes = loadfromName("clok-reply");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }
}
