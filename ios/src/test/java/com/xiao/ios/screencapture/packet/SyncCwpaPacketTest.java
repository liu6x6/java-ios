package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.packet.syncPacket.SyncCwpaPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncCwpaPacketTest extends PacketBaseTest {
    private static Logger logger = LoggerFactory.getLogger(SyncCwpaPacketTest.class);

    @Test
    public void testSyncCvrpPacket() throws Exception {
        byte[] data = loadfromName("cwpa-request1");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncCwpaPacket packet = SyncCwpaPacket.NewSyncCwpaPacketFromBytes(data);

        Assert.assertEquals(Packet.EmptyCFType,packet.clockRef);
        Assert.assertEquals(0x1135a74e0L, packet.DeviceClockRef);
        Assert.assertEquals(0x113573de0L, packet.CorrelationID);


        Assert.assertEquals("SYNC_CWPA{ClockRef:1, CorrelationID:113573de0, DeviceClockRef:1135a74e0}", packet.toString());

        logger.debug("{}",packet);
        testSerializationOfReply(packet);

    }

    public void testSerializationOfReply(SyncCwpaPacket clock) {
        long CFTypeID = 0x00007FA66CE20CB0L;

        byte[] replyBytes = clock.newReply(CFTypeID);
        byte[] expectedReplyBytes = loadfromName("cwpa-reply1");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }


    @Test(expectedExceptions = PacketException.class)
    public void testSyncCvrpPacket_error() throws Exception {
        byte[] data = loadfromName("cwpa-request1");
//        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncCwpaPacket packet = SyncCwpaPacket.NewSyncCwpaPacketFromBytes(data);


    }

    @Test(expectedExceptions = PacketException.class)
    public void testIncorrectClockRefProducesError() throws PacketException {
        byte[] brokenMessage = loadfromName("cwpa-request1");
        brokenMessage[9] = (byte) 0xFF;
        brokenMessage = ByteArrayUtil.copyArrayToEnd(brokenMessage, 4);
        SyncCwpaPacket.NewSyncCwpaPacketFromBytes(brokenMessage);
    }

    @Test(expectedExceptions = PacketException.class)
    public void  testIncorrectSubtypeProducesError() throws PacketException {
        byte[] brokenMessage = loadfromName("cwpa-request1");
        brokenMessage[17] = (byte) 0xFF;
        brokenMessage = ByteArrayUtil.copyArrayToEnd(brokenMessage, 4);
        var packe = SyncCwpaPacket.NewSyncCwpaPacketFromBytes(brokenMessage);
     }

}
