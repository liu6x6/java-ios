package com.xiao.ios.tools;

import com.xiao.ios.screencapture.IosDevice;
import com.xiao.ios.screencapture.Interfaces.CmSampleBufConsumer;
import com.xiao.ios.screencapture.MessageProcessor;
import com.xiao.ios.screencapture.UsbAdapter;
import com.xiao.ios.screencapture.coreMedia.AVFileWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.usb.UsbException;
import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class QuickTimeRecord {

    private static final Logger logger = LoggerFactory.getLogger(QuickTimeRecord.class);

    public void startWithConsumer(CmSampleBufConsumer consumer, IosDevice device, boolean audioOnly) throws Exception {
        device.enableQTConfig();
        UsbAdapter adapter = new UsbAdapter();
        Object stopSignal = new Object();
        MessageProcessor mp = new MessageProcessor(adapter,stopSignal,consumer,audioOnly);
        BlockingQueue<Object> stopSignalQueue = new LinkedBlockingQueue<>();
        adapter.startReading(device,mp, stopSignalQueue);
    }

    public void activate(IosDevice device) {
        try {
            device.enableQTConfig();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void deactivate(IosDevice device) throws UnsupportedEncodingException, UsbException {
        device.disableQTConfig();
    }

    public File recordAudioWav(String filePath) throws IOException {
        Files.deleteIfExists(Path.of(filePath));
        File wavFile = new File(filePath);
        if (wavFile.createNewFile()) {
            logger.info("Created new record audio file {}", wavFile);
        }
        return wavFile;
    }

    public void recordAudioWav(String wavFilePath, String h264FilePath, IosDevice device) throws Exception {
        File wavFile = recordAudioWav(wavFilePath);
        File h264File = recordAudioWav(h264FilePath);
        AVFileWriter avFileWriter = new AVFileWriter(h264File, wavFile);
        startWithConsumer(avFileWriter,device,false);
    }
}
