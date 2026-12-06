package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.packet.syncPacket.SyncCvrpPacket;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class SyncCvrpPacketTest extends PacketBaseTest {
    private static Logger logger = LoggerFactory.getLogger(SyncCvrpPacketTest.class);
    private static String expectedCvrpString = "SYNC_CVRP{ClockRef:1, CorrelationID:1135659d0, DeviceClockRef:113538da0, Payload:StringKeyDict:[{PreparedQueueHighWaterLevel : StringKeyDict:[{flags : Int32[1]},{value : UInt64[5]},{timescale : Int32[30]},{epoch : UInt64[0]},]},{PreparedQueueLowWaterLevel : StringKeyDict:[{flags : Int32[1]},{value : UInt64[3]},{timescale : Int32[30]},{epoch : UInt64[0]},]},{FormatDescription : fdsc:{MediaType:Video, VideoDimension:(1126x2436), Codec:AVC-1, PPS:27640033ac5680470133e69e6e04040404, SPS:28ee3cb0, Extensions:IndexKeyDict:[{49 : IndexKeyDict:[{105 : 0x01640033ffe1001127640033ac5680470133e69e6e0404040401000428ee3cb0fdf8f800},]},{52 : H.264},]}},]}";

    @Test
    public void testSyncCvrpPacket() throws Exception {
        byte[] data = loadfromName("cvrp-request");
        data = ByteArrayUtil.copyArrayToEnd(data, 4);

        SyncCvrpPacket packet = SyncCvrpPacket.NewSyncCvrpPacketFromBytes(data);
        Assert.assertEquals(3,packet.Payload.entries.size());

        Assert.assertEquals(Packet.EmptyCFType,packet.clockRef);
        Assert.assertEquals(0x113538da0L, packet.DeviceClockRef);
        Assert.assertEquals(0x1135659d0L, packet.CorrelationID);

//        Assert.assertEquals(expectedCvrpString, packet.toString());

        logger.debug("{}",packet);
//        testSerializationOfCvrpReply(packet);

    }

    public void testSerializationOfCvrpReply(SyncCvrpPacket clock) {
        long CFTypeID = 0x00007FA66CD10250L;

        byte[] replyBytes = clock.newReply(CFTypeID);
        byte[] expectedReplyBytes = loadfromName("cvrp-reply");

        Assert.assertEquals(expectedReplyBytes, replyBytes);
    }
}
