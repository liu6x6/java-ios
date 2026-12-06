package com.xiao.ios.screencapture.packet;

import com.xiao.ios.screencapture.common.Constance;
import org.javatuples.Pair;
import org.javatuples.Triplet;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class UtilTest {

    public class TestObject4 {
        public byte[] data;
        public byte[] expectedBytes;
        public long expectedClockRef;
        public long expectedCorrelationID;

        public TestObject4(byte[] data1, byte[] data2, long typeId, long value) {
            this.data = data1;
            this.expectedBytes = data2;
            this.expectedClockRef = typeId;
            this.expectedCorrelationID = value;
        }
    }

    @BeforeMethod
    public void setUp() {

    }


    private Triplet<byte[],byte[],Long> createAsynFeedPacket()  {
        ByteBuffer byteBuffer = ByteBuffer.allocate(20);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt( Constance.ASYN_PACKET_MAGIC);
        byteBuffer.putLong(0xff1233aabbcc00L);
        byteBuffer.putInt( Constance.FEED);

        long expectedClockRef = 0xff1233aabbcc00L;

        byte[] expectedBytes = new byte[] {1, 2, 3, 4};
        byteBuffer.put(expectedBytes);

        return new Triplet<>(byteBuffer.array(), expectedBytes, expectedClockRef);

    }

    private TestObject4 createSyncClokPacket()  {
        ByteBuffer byteBuffer = ByteBuffer.allocate(28);
        byteBuffer.order(ByteOrder.LITTLE_ENDIAN);
        byteBuffer.putInt( Constance.SYNC_PACKET_MAGIC);
        byteBuffer.putLong(0xff1233aabbcc00L);
        byteBuffer.putInt( Constance.FEED);

        long expectedCorrelationID = 0xFFDDFFAAL;
        byteBuffer.putLong(expectedCorrelationID);

        long expectedClockRef = 0xff1233aabbcc00L;
        byte[] expectedBytes =new byte[] {1, 2, 3, 4};
        byteBuffer.put(expectedBytes);

        return new TestObject4(byteBuffer.array(),expectedBytes,expectedClockRef,expectedCorrelationID);
    }


    @Test
    public void TestParseAsynHeader() throws Exception {
        Triplet<byte[],byte[],Long> triplet = createAsynFeedPacket();
        byte[] data = triplet.getValue0();
        byte[] expectedBytes = triplet.getValue1();
        long expectedClockRef = triplet.getValue2();

        Pair<byte[], Long> pair =  Packet.parseAsyncHeader(data,Constance.FEED);
        byte[] remainingBytes = pair.getValue0();
        long clockRef = pair.getValue1();

        Assert.assertEquals(expectedClockRef,clockRef);
        Assert.assertEquals(expectedBytes,remainingBytes);

    }

    @Test(expectedExceptions = PacketException.class)
    public void TestParseAsynHeader_exception() throws Exception {
        Triplet<byte[],byte[],Long> triplet = createAsynFeedPacket();
        byte[] data = triplet.getValue0();

        Packet.parseAsyncHeader(data,Constance.TJMP);

        data[0] = 80;
        Packet.parseAsyncHeader(data,Constance.FEED);

    }

    @Test
    public void TestParseSyncHeader() throws PacketException {
        TestObject4 testObject4 = createSyncClokPacket();
        var data = testObject4.data;
        var expectedBytes = testObject4.expectedBytes;
        var expectedClockRef = testObject4.expectedClockRef;
        var expectedCorrelationID = testObject4.expectedCorrelationID;

        Triplet<byte[], Long,Long> pair =  Packet.parseSyncHeader(data,Constance.FEED);
        byte[] remainingBytes = pair.getValue0();
        long clockRef = pair.getValue1();
        long crrelationID = pair.getValue2();

        Assert.assertEquals(expectedClockRef,clockRef);
        Assert.assertEquals(expectedBytes,remainingBytes);
        Assert.assertEquals(expectedCorrelationID,crrelationID);


    }




}
