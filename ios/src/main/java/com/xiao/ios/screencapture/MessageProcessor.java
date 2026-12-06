package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.Interfaces.CmSampleBufConsumer;
import com.xiao.ios.screencapture.Interfaces.UsbDataReceiver;
import com.xiao.ios.screencapture.Interfaces.UsbWriter;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.coreMedia.AVFileWriterException;
import com.xiao.ios.screencapture.coreMedia.CMClock;
import com.xiao.ios.screencapture.coreMedia.CMSampleBufferException;
import com.xiao.ios.screencapture.coreMedia.CMTime;
import com.xiao.ios.screencapture.dict.StringKeyDict;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.screencapture.packet.*;
import com.xiao.ios.screencapture.packet.syncPacket.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;


public class MessageProcessor implements UsbDataReceiver {

    private static final Logger logger = LoggerFactory.getLogger(MessageProcessor.class);

    public interface ClockBuilder {
        CMClock build(long id);
    }

    private UsbWriter usbWriter;
    private Object stopSignal;
    CMClock clock;
    CMClock localAudioClock;
    long needClockRef;              //type CFTypeID = uint64
    byte[] needMessage;
    int audioSamplesReceived;
    int videoSamplesReceived;
    CmSampleBufConsumer cmSampleBufConsumer;
    ClockBuilder clockBuilder;
    long deviceAudioClockRef;       //  CFTypeID = uint64
    Object releaseWaiter;
    boolean firstAudioTimeTaken;
    CMTime startTimeDeviceAudioClock;
    CMTime startTimeLocalAudioClock;
    CMTime lastEatFrameReceivedDeviceAudioClockTime;
    CMTime lastEatFrameReceivedLocalAudioClockTime;

    private boolean audioOnly;

    private CMClock getClock() {
        if (clock == null) {
            if (clockBuilder == null) {
                return CMClock.NewCMClockWithHostTime(0);
            }
            return clockBuilder.build(0);
        }
        return clock;
    }

    public MessageProcessor(UsbWriter usbWriter, Object stopSignal, CmSampleBufConsumer cmSampleBufConsumer, ClockBuilder clockBuilder, boolean audioOnly) {
        this.usbWriter = usbWriter;
        this.stopSignal = stopSignal;
        this.cmSampleBufConsumer = cmSampleBufConsumer;
        this.clockBuilder = clockBuilder;
        this.audioOnly = audioOnly;
    }

    public MessageProcessor(UsbWriter usbWriter, Object stopSignal, CmSampleBufConsumer cmSampleBufConsumer, boolean audioOnly) {
        ClockBuilder builder = CMClock::NewCMClockWithHostTime;
        this.usbWriter = usbWriter;
        this.stopSignal = stopSignal;
        this.cmSampleBufConsumer = cmSampleBufConsumer;
        this.clockBuilder = builder;
        this.audioOnly = audioOnly;
    }

    // create 4 byte as a int value LittleEndian
    public void receiveData(byte[] data) throws QuickTimeException, AVFileWriterException, IOException, NSNumberException, CMSampleBufferException, PacketException, InterruptedException {
        int dataType = ByteArrayUtil.readFirstInt(data);
        switch (dataType) {
            case Constance.PING_PACKET_MAGIC:
                logger.info("PING received");
                usbWriter.writeDataToUsb(Ping.NewPingPacketAsBytes());
                break;
            case Constance.SYNC_PACKET_MAGIC:
                handleSyncPacket(data);
                break;
            case Constance.ASYN_PACKET_MAGIC:
                handleAsyncPacket(data);
                break;
            default:
                logger.error("received unknown packet type: {}, stopSignal = {}", ByteArrayUtil.readFirstInt(data), stopSignal);
        }
        stop();
    }

    public void handleSyncPacket(byte[] data) throws QuickTimeException, NSNumberException, IOException, PacketException, InterruptedException {
        int type = ByteArrayUtil.readInt(data, 12);
        switch (type) {
            case Constance.OG:
                SyncOgPacket ogPacket = SyncOgPacket.NewSyncOgPacketFromBytes(data);
                logger.info("received OG {}", ogPacket);
                byte[] replyBytes = ogPacket.newReply();
                usbWriter.writeDataToUsb(replyBytes);
                break;
            case Constance.CWPA:
                SyncCwpaPacket cwpaPacket = SyncCwpaPacket.NewSyncCwpaPacketFromBytes(data);
                logger.info("received SyncCwpaPacket {}", cwpaPacket);

                long clockRef = cwpaPacket.DeviceClockRef + 1000;
                localAudioClock = CMClock.NewCMClockWithHostTime(clockRef);
                deviceAudioClockRef = cwpaPacket.DeviceClockRef;

                if (!audioOnly) {
                    StringKeyDict dict = AsyncPacket.CreateHpd1DeviceInfoDict();
                    byte[] deviceInfo = AsyncPacket.NewAsynHpd1Packet(dict);
                    logger.info("Sending ASYN HPD1");
                    usbWriter.writeDataToUsb(deviceInfo);
                    usbWriter.writeDataToUsb(deviceInfo); // why send it twice?
                }
                logger.debug("Send CWPA-RPLY {correlation:{}, clockRef:{}}", cwpaPacket.CorrelationID, cwpaPacket.getClockRef());
//                logger.debug("cwpaPacket.newReply data = \n{}",HexDump.hexDump2(cwpaPacket.newReply(clockRef)));
                usbWriter.writeDataToUsb(cwpaPacket.newReply(clockRef));

                StringKeyDict dict1 = AsyncPacket.CreateHpa1DeviceInfoDict();

                byte[] deviceInfo1 = AsyncPacket.NewAsynHpa1Packet(dict1, cwpaPacket.getClockRef());
                usbWriter.writeDataToUsb(deviceInfo1);
                logger.info("Sending ASYN HPA1");
                break;
            case Constance.CVRP:
                SyncCvrpPacket cvrpPacket = SyncCvrpPacket.NewSyncCvrpPacketFromBytes(data);
                logger.info("received SyncCvrpPacket {}", cvrpPacket);

                needClockRef = cvrpPacket.DeviceClockRef;
                needMessage = Packet.asyncNeedPacketBytes(this.needClockRef);
                logger.debug("Send NEED {}", this.needClockRef);
                usbWriter.writeDataToUsb(needMessage);
                long clockRef2 = cvrpPacket.DeviceClockRef + 0x1000AF;
                logger.debug("Send CVRP-RPLY {correlation:{}, clockRef:{}}", Long.toHexString(cvrpPacket.CorrelationID), Long.toHexString(clockRef2));
                usbWriter.writeDataToUsb(cvrpPacket.newReply(clockRef2));
                break;
            case Constance.CLOK:
                SyncClokPacket clockPacket = SyncClokPacket.NewSyncClokPacketFromBytes(data);
                logger.debug("received SyncClokPacket {}", clockPacket);
                long clockRef3 = clockPacket.getClockRef() + 0x10000;
                clock = CMClock.NewCMClockWithHostTime(clockRef3);
                logger.debug("Send CLOK-RPLY {correlation:{}, clockRef:{}}", Long.toHexString(clockPacket.CorrelationID), clockRef3);
                usbWriter.writeDataToUsb(clockPacket.newReply(clockRef3));
                break;
            case Constance.TIME:
                SyncTimePacket timePacket = SyncTimePacket.NewSyncTimePacketFromBytes(data);
                logger.debug("received SyncTimePacket {}", timePacket);

                CMTime timeToSend = getClock().getTime();
                byte[] replyBytes2 = timePacket.newReply(timeToSend);
                logger.debug("Send TIME-REPLY {correlation:{}, time:{}}", timePacket.CorrelationID, timeToSend);
                usbWriter.writeDataToUsb(replyBytes2);
                break;
            case Constance.PacketType.AFMT:
                SyncAfmtPacket afmtPacket = SyncAfmtPacket.NewSyncAfmtPacketFromBytes(data);
                logger.debug("received SyncAfmtPacket: {}", afmtPacket);
                byte[] replyBytes3 = afmtPacket.newReply();
                logger.debug("Send AFMT-REPLY {correlation:{}}", afmtPacket.CorrelationID);
                usbWriter.writeDataToUsb(replyBytes3);
                break;
            case Constance.PacketType.SKEW:
                SyncSkewPacket syncSkewPacket = SyncSkewPacket.NewSyncSkewPacketFromBytes(data);
                logger.debug("received SyncSkewPacket: {}", syncSkewPacket);
                double skewValue = CMClock.calculateSkew(startTimeLocalAudioClock, lastEatFrameReceivedLocalAudioClockTime, startTimeDeviceAudioClock, lastEatFrameReceivedDeviceAudioClockTime);
                logger.debug("SyncSkewPacket will Replay {}", skewValue);
                usbWriter.writeDataToUsb(syncSkewPacket.newReply(skewValue));
                break;
            case Constance.PacketType.STOP:
                SyncStopPacket stopPacket = SyncStopPacket.NewSyncStopPacketFromBytes(data);
                logger.debug("received: SyncStopPacket {}", stopPacket);
                usbWriter.writeDataToUsb(stopPacket.newReply());
                break;
            default:
                logger.debug("received unknown sync packet type:{}", data);
                stop();
        }
    }

    public void handleAsyncPacket(byte[] data) throws QuickTimeException, AVFileWriterException, IOException, NSNumberException, CMSampleBufferException, PacketException, InterruptedException {
        int packageType = ByteArrayUtil.readInt(data, 12);
        switch (packageType) {
            case Constance.AsyncPacketType.EAT:
                audioSamplesReceived++;
                AsyncCmSampleBufPacket eatPacket = AsyncCmSampleBufPacket.NewAsynCmSampleBufPacketFromBytes(data);
                if (!firstAudioTimeTaken) {
                    startTimeDeviceAudioClock = eatPacket.cmSampleBuf.outputPresentationTimestamp;
                    startTimeLocalAudioClock = localAudioClock.getTime();
                    lastEatFrameReceivedDeviceAudioClockTime = eatPacket.cmSampleBuf.outputPresentationTimestamp;
                    lastEatFrameReceivedLocalAudioClockTime = startTimeLocalAudioClock;
                    firstAudioTimeTaken = true;
                } else {
                    lastEatFrameReceivedDeviceAudioClockTime = eatPacket.cmSampleBuf.outputPresentationTimestamp;
                    lastEatFrameReceivedLocalAudioClockTime = localAudioClock.getTime();
                }
                cmSampleBufConsumer.consume(eatPacket.cmSampleBuf); // need try catch?
                if (audioSamplesReceived % 100 == 0) {
                    logger.debug("RCV Audio Samples:{}", audioSamplesReceived);
                }
                break;
            case Constance.AsyncPacketType.FEED:

                AsyncCmSampleBufPacket feedPacket;
                try {
                    feedPacket = AsyncCmSampleBufPacket.NewAsynCmSampleBufPacketFromBytes(data);
                } catch (Exception e) {
                    logger.error("Error parsing FEED packet: {},e:{}", data);
                    usbWriter.writeDataToUsb(needMessage);
                    return;
                }
                videoSamplesReceived++;
                cmSampleBufConsumer.consume(feedPacket.cmSampleBuf);

                if (videoSamplesReceived % 500 == 0) {
                    logger.info("Recd({}) last:{}", videoSamplesReceived, feedPacket);
                }
                usbWriter.writeDataToUsb(needMessage);
                break;
            case Constance.AsyncPacketType.SPRP:
                AsyncSprpPacket sprpPacket = AsyncSprpPacket.NewAsynSprpPacketFromBytes(data);
                logger.info("{}", sprpPacket);
                break;
            case Constance.AsyncPacketType.TJMP:
                AsyncTjmpPacket tjmpPacket = AsyncTjmpPacket.NewAsynTjmpPacketFromBytes(data);
                logger.info("{}", tjmpPacket);
                break;
            case Constance.AsyncPacketType.SRAT:
                AsyncSratPacket sratPacket = AsyncSratPacket.NewAsynSratPacketFromBytes(data);
                logger.info("{}", sratPacket);
                break;
            case Constance.AsyncPacketType.TBAS:
                AsyncTbasPacket tbasPacket = AsyncTbasPacket.NewAsynTbasPacketFromBytes(data);
                logger.info("{}", tbasPacket);
                break;
            case Constance.AsyncPacketType.RELS:
                AsyncRelsPacket relsPacket = AsyncRelsPacket.newAsyncRelsPacketFromBytes(data);
                logger.info("{}", relsPacket);
                break;
            default:
                logger.error("received unknown async packet type:{}", data);
                stop();
        }
    }

    public void stop() {
        logger.info("stop the Message processor.");
    }

    //CloseSession shuts down the streams on the device by sending HPA0 and HPD0
    //messages and waiting for RELS messages.
    public void closeSession() throws InterruptedException, IOException {
        logger.info("Telling device to stop streaming..");
        usbWriter.writeDataToUsb(Packet.newAsyncHPA0(deviceAudioClockRef));
        usbWriter.writeDataToUsb(Packet.newAsyncHPD0());
        logger.info("Waiting for device to tell us to stop..");
        usbWriter.writeDataToUsb(Packet.newAsyncHPD0());
        logger.info("OK. Ready to release USB Device.");
    }

}
