package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.Interfaces.CmSampleBufConsumer;
import com.xiao.ios.screencapture.Interfaces.UsbWriter;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.coreMedia.AVFileWriterException;
import com.xiao.ios.screencapture.coreMedia.CMClock;
import com.xiao.ios.screencapture.coreMedia.CMSampleBuffer;
import com.xiao.ios.screencapture.coreMedia.CMSampleBufferException;
import com.xiao.ios.screencapture.packet.*;
import com.xiao.ios.screencapture.packet.syncPacket.SyncClokPacket;
import com.xiao.ios.screencapture.packet.syncPacket.SyncCvrpPacket;
import com.xiao.ios.screencapture.packet.syncPacket.SyncCwpaPacket;
import com.xiao.ios.screencapture.packet.syncPacket.SyncTimePacket;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.ByteUtils;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;


public class MessageProcessorTest extends PacketBaseTest {

    private static final Logger logger = LoggerFactory.getLogger(MessageProcessorTest.class);

    class SyncTestCase {
        private byte[] receivedData;
        private List<byte[]> expectedReply;
        private String description;

        public SyncTestCase(byte[] receivedData, List<byte[]> expectedReply, String description) {
            this.receivedData = receivedData;
            this.expectedReply = expectedReply;
            this.description = description;
        }

        public byte[] getReceivedData() {
            return receivedData;
        }

        public List<byte[]> getExpectedReply() {
            return expectedReply;
        }

        public byte[] getExpectedReply1() throws IOException {
            if (expectedReply.size() == 1) {
                return expectedReply.get(0);
            } else {
//                ArrayUtils.addAll()
                byte[] reply = ByteUtils.concat(expectedReply);
                return reply;
            }
        }

        public String getDescription() {
            return description;
        }
    }

    public class UsbTestDummy implements UsbWriter, CmSampleBufConsumer {

        private ByteArrayOutputStream dataReceiver = new ByteArrayOutputStream();

        public void setCmSampleBuffer(CMSampleBuffer cmSampleBuffer) {
            this.cmSampleBuffer = cmSampleBuffer;
        }

        private CMSampleBuffer cmSampleBuffer;

        public ByteArrayOutputStream getDataReceiver() {
            return dataReceiver;
        }

        public CMSampleBuffer getCmSampleBuffer() {
            return cmSampleBuffer;
        }

        @Override
        public void writeDataToUsb(byte[] data) throws IOException {
            if (data == null) {
                logger.error("data is null");
                return;
            }
            dataReceiver.write(data);
        }

        @Override
        public void consume(CMSampleBuffer buf) throws InterruptedException {
            this.cmSampleBuffer = buf;
        }

        public void stop() {
            // Implement stop logic if necessary
            System.out.println("stop");
        }

        public void resetData() throws IOException {
            dataReceiver.close();
            dataReceiver = new ByteArrayOutputStream();
        }
    }

    @Test
    public void testMessageProcessorStopsOnUnknownPacket() throws Exception {
        UsbTestDummy usbDummy = new UsbTestDummy();
        BlockingQueue<Object> stopChannel = new ArrayBlockingQueue<>(1);

        MessageProcessor mp = new MessageProcessor(usbDummy, stopChannel, usbDummy, false);
        new Thread(() -> {
            try {
                mp.receiveData(new byte[4]);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

        stopChannel.take(); // waits for the stop signal

    }


    @Test
    public void testMessageProcessorRespondsCorrectlyToSyncMessages() throws InterruptedException, PacketException, NSNumberException, QuickTimeException, IOException {
        byte[] ping =  Ping.NewPingPacketAsBytes();
        ping = ByteArrayUtil.copyArrayToEnd(ping,4);

        byte[] afmt = loadfromName("afmt-request");
        afmt = ByteArrayUtil.copyArrayToEnd(afmt,4);

        byte[] clok = loadfromName("clok-request");
        clok = ByteArrayUtil.copyArrayToEnd(clok,4);
        SyncClokPacket parsedClokRequest = SyncClokPacket.NewSyncClokPacketFromBytes(clok);

        byte[] cvrp = loadfromName("cvrp-request");
        cvrp = ByteArrayUtil.copyArrayToEnd(cvrp,4);
        SyncCvrpPacket parsedCvrpRequest = SyncCvrpPacket.NewSyncCvrpPacketFromBytes(cvrp);

        byte[] cwpa = loadfromName("cwpa-request1");
        cwpa = ByteArrayUtil.copyArrayToEnd(cwpa,4);
        SyncCwpaPacket parsedCwpaRequest = SyncCwpaPacket.NewSyncCwpaPacketFromBytes(cwpa);
        byte[] daviceInfo = AsyncPacket.NewAsynHpd1Packet(AsyncPacket.CreateHpd1DeviceInfoDict());
        byte[] cwap_replay = parsedCwpaRequest.newReply(parsedCwpaRequest.DeviceClockRef + 1000);
        logger.debug("cwap_replay  = \n{}", HexDump.hexDump2(cwap_replay));


        byte[] og = loadfromName("og-request");
        og = ByteArrayUtil.copyArrayToEnd(og,4);

        byte[] stop = loadfromName("stop-request");
        stop = ByteArrayUtil.copyArrayToEnd(stop,4);

        List<SyncTestCase> cases = List.of(
                new SyncTestCase(ping,
                        List.of(Ping.NewPingPacketAsBytes()),
                        "Expect Ping as a response to a ping packet"),
                new SyncTestCase(afmt,
                        List.of(loadfromName("afmt-reply")),
                        "Expect correct reply for afmt"),
                new SyncTestCase(clok,
                        List.of(parsedClokRequest.newReply(parsedClokRequest.getClockRef() + 0x10000)),
                        "Expect correct reply for clok"),
                new SyncTestCase(cvrp,
                        List.of(Packet.asyncNeedPacketBytes(parsedCvrpRequest.DeviceClockRef),
                                parsedCvrpRequest.newReply(parsedCvrpRequest.DeviceClockRef + 0x1000AF)),
                        "Expect correct reply for cvrp"),
                new SyncTestCase(cwpa,
                        List.of(
                                daviceInfo,
                                daviceInfo,
                                cwap_replay,
                                AsyncPacket.NewAsynHpa1Packet(AsyncPacket.CreateHpa1DeviceInfoDict(),parsedCwpaRequest.getClockRef())),
                        "Expect correct reply for cwpa"),
                new SyncTestCase(og,
                        List.of(loadfromName("og-reply")),
                        "Expect correct reply for og"),
                new SyncTestCase(stop,
                        List.of(loadfromName("stop-reply")),
                        "Expect correct reply for stop")
        );


        CMClock clock = CMClock.NewCMClockWithHostTime(5);

        UsbTestDummy usbDummy = new UsbTestDummy();
        BlockingQueue<Object>  stopChannel = new ArrayBlockingQueue<>(1);
        MessageProcessor mp = new MessageProcessor(usbDummy, stopChannel, usbDummy,
                id -> clock,false);

        for (SyncTestCase testCase : cases) {
//            new Thread(() -> {
                try {
                    mp.receiveData(testCase.getReceivedData());
                } catch (Exception e) {
                    e.printStackTrace();
                }
//            }).start();

            // need clean the data
            byte[] expectedResponse = testCase.getExpectedReply1();
            byte[] response = usbDummy.getDataReceiver().toByteArray();
            Assert.assertEquals(response, expectedResponse, testCase.getDescription());
            usbDummy.resetData();

        }
    }

    public class TO {
        public byte[] receivedData;
        public SyncTimePacket timeRequest ;

        public TO(byte[] receivedData, SyncTimePacket timeRequest) {
            this.receivedData = receivedData;
            this.timeRequest = timeRequest;
        }
    }

    @Test
    public void TestMessageProcessorRespondsCorrectlyToTimeSyncMessages() throws Exception {

        byte[] time = loadfromName("time-request1");
        time = ByteArrayUtil.copyArrayToEnd(time,4);
        SyncTimePacket timeRequest = SyncTimePacket.NewSyncTimePacketFromBytes(time);

        Map<String,TO> testMap = new HashMap<>();
        TO t = new TO(time,timeRequest);
        testMap.put("check on time request it sends a reply valid CMTime and correlationID",t);

        CMClock clock = CMClock.NewCMClockWithHostTime(5);

        UsbTestDummy usbDummy = new UsbTestDummy();
        BlockingQueue<Object>  stopChannel = new ArrayBlockingQueue<>(1);
        MessageProcessor mp = new MessageProcessor(usbDummy, stopChannel, usbDummy,
                id -> clock,false);

        //            new Thread(() -> {
        try {
            mp.receiveData(t.receivedData);
        } catch (Exception e) {
            e.printStackTrace();
        }
//            }).start();

        byte[] response = usbDummy.getDataReceiver().toByteArray();
        int length = ByteArrayUtil.readFirstInt(response);
        int magic = ByteArrayUtil.readInt(response,4);
        long correlationID = ByteArrayUtil.readLong(response,8);

        Assert.assertEquals(response.length,length);

        Assert.assertEquals(Constance.REPLY_PACKET_MAGIC, magic);
        Assert.assertEquals(timeRequest.CorrelationID, correlationID);

        usbDummy.resetData();

    }


    @Test
    public void TestMessageProcessorForwardsFeed() throws Exception {
        byte[] feed = loadfromName("asyn-feed");
        feed = ByteArrayUtil.copyArrayToEnd(feed,4);


        UsbTestDummy usbDummy = new UsbTestDummy();
        BlockingQueue<Object> stopChannel = new ArrayBlockingQueue<>(1);

        MessageProcessor mp = new MessageProcessor(usbDummy, stopChannel, usbDummy, false);
//        new Thread(() -> {
            try {
                mp.receiveData(feed);
            } catch (Exception e) {
                e.printStackTrace();
            }
//        }).start();

//        stopChannel.take(); // waits for the stop signal

        CMSampleBuffer response = usbDummy.getCmSampleBuffer();

        String expected = "{OutputPresentationTS:CMTime{95911997690984/1000000000, flags:KCMTimeFlagsHasBeenRounded, epoch:0}, NumSamples:1, Nalus:[{len:30 type:SEI},{len:90712 type:IDR},], fdsc:fdsc:{MediaType:Video, VideoDimension:(1126x2436), Codec:AVC-1, PPS:27640033ac5680470133e69e6e04040404, SPS:28ee3cb0, Extensions:IndexKeyDict:[{49 : IndexKeyDict:[{105 : 0x01640033ffe1001127640033ac5680470133e69e6e0404040401000428ee3cb0fdf8f800},]},{52 : H.264},]}, attach:IndexKeyDict:[{28 : IndexKeyDict:[{46 : Float64[2436.000000]},{47 : Float64[2436.000000]},]},{29 : Int32[0]},{26 : IndexKeyDict:[{46 : Float64[1126.000000]},{47 : Float64[2436.000000]},{45 : Float64[0.000000]},{44 : Float64[0.000000]},]},{27 : IndexKeyDict:[{46 : Float64[1126.000000]},{47 : Float64[2436.000000]},{45 : Float64[0.000000]},{44 : Float64[0.000000]},]},], sary:IndexKeyDict:[{4 : %!s(bool=false)},], SampleTimingInfoArray:{Duration:CMTime{1/60, flags:KCMTimeFlagsHasBeenRounded, epoch:0}, PresentationTS:CMTime{95911997690984/1000000000, flags:KCMTimeFlagsHasBeenRounded, epoch:0}, DecodeTS:CMTime{0/0, flags:KCMTimeFlagsValid, epoch:0}}}";

        logger.debug("response CMSampleBuffer = \n {}", response.toString());
        Assert.assertEquals(expected, response.toString());
    }

     @Test
    public void  TestMessageProcessorShutdownMessagesAreCorrect() throws NSNumberException, AVFileWriterException, CMSampleBufferException, QuickTimeException, IOException, InterruptedException, PacketException {
         UsbTestDummy usbDummy = new UsbTestDummy();
         usbDummy.setCmSampleBuffer(new CMSampleBuffer());

         BlockingQueue<Object> stopChannel = new ArrayBlockingQueue<>(1);

         MessageProcessor mp = new MessageProcessor(usbDummy, stopChannel, usbDummy, false);

         mp.closeSession();

        byte[] expectedHPA0 = Packet.newAsyncHPA0(0x0);
        byte[] expectedHPD0 = Packet.newAsyncHPD0();

         byte[] hpa0 = usbDummy.dataReceiver.toByteArray();
         Assert.assertEquals(expectedHPA0, hpa0);

         usbDummy.resetData();
         byte[] hpd0 = usbDummy.dataReceiver.toByteArray();
         Assert.assertEquals( expectedHPD0, hpd0);

         byte[] rels = loadfromName("asyn-rels");
         rels = ByteArrayUtil.copyArrayToEnd(rels,4);

         mp.receiveData(rels);
         mp.receiveData(rels);
         Assert.assertEquals( expectedHPD0, usbDummy.getDataReceiver().toByteArray());

    }

}
