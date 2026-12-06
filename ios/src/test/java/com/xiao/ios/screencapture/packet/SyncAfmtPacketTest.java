package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.coreMedia.AudioStreamBasicDescription;
import com.xiao.ios.screencapture.packet.syncPacket.SyncAfmtPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;


public class SyncAfmtPacketTest extends PacketBaseTest {

    private static Logger logger = LoggerFactory.getLogger(SyncAfmtPacketTest.class);
    @Test
    public void testSyncAfmtPacket() throws Exception {
        byte[] data = loadfromName("afmt-request");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncAfmtPacket packet = SyncAfmtPacket.NewSyncAfmtPacketFromBytes(data);
        Assert.assertEquals(0x7fa66ce20cb0L, packet.clockRef);
        AudioStreamBasicDescription expectedAsbd = AudioStreamBasicDescription.defaultDescription();
        expectedAsbd.setFormatFlags(0x4c);

        logger.debug("{}",expectedAsbd);
        logger.debug("{}",packet.audioStreamBasicDescription);
//        Assert.assertEquals(expectedAsbd, packet.audioStreamBasicDescription);

        testSerializationOfAfmtReply(packet);

    }

    public void testSerializationOfAfmtReply(SyncAfmtPacket clock) throws Exception {

        byte[] replyBytes = clock.newReply();
        byte[] expectedReplyBytes = loadfromName("afmt-reply");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }
}
