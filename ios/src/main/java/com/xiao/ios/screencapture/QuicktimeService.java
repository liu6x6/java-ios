package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.coreMedia.AVFileWriter;
import com.xiao.ios.screencapture.usb.LibUSBUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

public class QuicktimeService {

    private String deviceUDID;
    private IosDevice iosDevice;

    static Logger logger = LoggerFactory.getLogger(QuicktimeService.class);

    public QuicktimeService(String deviceUDID) throws QuickTimeException {
        this.deviceUDID = deviceUDID;
        findUSBDevice(deviceUDID);
    }

    // Find the usb device
    public void findUSBDevice(String deviceUDID) throws QuickTimeException {
        if (deviceUDID == null || deviceUDID.isEmpty()) {
            logger.error("deviceUDID is null or empty");
            throw new QuickTimeException("Could not find usbDevice deviceUDID = " + deviceUDID);
        }
        this.deviceUDID = deviceUDID;
        //            UsbDevice usbDevice = USBUtil.shareInstance().findUsbdevice(deviceUDID);
        iosDevice = LibUSBUtil.findiOSdevice(deviceUDID);
    }


    public void startRecord(String videoPath, String waveSound) throws Exception {
        logger.info("deviceUDID = {}", this.deviceUDID);
        // if we could not create the waveSound file, we need throws exception
        File wavFile = new File(waveSound);
        File viedoFile = new File(videoPath);
        if (wavFile.exists()) {
            logger.info("wav file exists.");
        } else {
            if (wavFile.createNewFile()) {
                logger.info("new wav file created.");
            }
        }
        if (viedoFile.exists()) {
            logger.info("video file exists");
        } else {
            if (viedoFile.createNewFile()) {
                logger.info("new video file created.");
            }
        }
        logger.info("Start h264 and wav file");

        AVFileWriter avFileWriter = new AVFileWriter(wavFile,viedoFile);

        startWithConsumer(avFileWriter,iosDevice,false);

    }

//    TBD  should be better
//    public void startWithConsumer(AVFileWriter avFileWriter,IosDevice2 device,boolean audioOnly) throws Exception {
//        // enable the QTConfig
//
//        UsbAdapter adapter = new UsbAdapter();
//
//        MessageProcessor messageProcessor = new MessageProcessor(adapter,null,avFileWriter,audioOnly);
//        adapter.startReading(device,messageProcessor,null);
//
//    }

    public void startWithConsumer(AVFileWriter avFileWriter,IosDevice device,boolean audioOnly) throws Exception {
        // enable the QTConfig
        device.enableQTConfig();

        UsbAdapter adapter = new UsbAdapter();

        MessageProcessor messageProcessor = new MessageProcessor(adapter,null,avFileWriter,audioOnly);
        adapter.startReading(device,messageProcessor,null);

    }

    public void startUDP(String host, int port) {
        logger.info("Start UDP server on {}:{}", host, port);
    }

//     TBD
    public void recordGstreamer() {
        logger.info("Start with GStream ");
    }
}
