package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.archive.NSError;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


public class GraphicsOpenglChannel extends Channel {

    private static final Logger logger = LoggerFactory.getLogger(GraphicsOpenglChannel.class);

    private boolean isRunning = false;

    public GraphicsOpenglChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    @Override
    public String getServiceName() {
        return Instruments.SERVICE.GRAPHICS_OPENGL;
    }

    public void getFPS() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("availableStatistics", null, this.getChannelCode());
        logger.info("fps");
    }

    private void startRead() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("availableStatistics", null, this.getChannelCode());
        if (message.payloadObject instanceof NSDictionary && ((NSDictionary) message.payloadObject).containsKey("NSCode")) {
            // is NSError
            NSError error = new NSError((NSDictionary) message.payloadObject);
            NSString errorString = (NSString) error.getUserInfo().get(NSError.UserInfoKey.NS_LOCALIZED_DESCRIPTION);
            logger.error("Failed call selector availableStatistics, error = {}",errorString);
            throw new InstrumentsException(errorString.getContent());
        }

        logger.info(message.toString());

        DTXMessage message1 = getDTXStream().invokeMethod("driverNames", null, this.getChannelCode());
        logger.info(message1.toString());

        List arguments = new ArrayList();
        arguments.add(10.0);
        DTXMessage message2 = getDTXStream().invokeMethod("setSamplingRate:", arguments, this.getChannelCode());
        logger.info(message2.toString());

        List arguments1 = new ArrayList();
        arguments1.add(0.0);
        DTXMessage message3 = getDTXStream().invokeMethod("startSamplingAtTimeInterval:", arguments1, this.getChannelCode());
        logger.info(message3.toString());
    }

    private void stop() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("stopSampling", null, this.getChannelCode());
        logger.info(message.toString());
    }

    public void startReadFPS() throws IOException, InstrumentsException {
        logger.info("start to readFPS");
        if (isRunning == false) {
            startRead();
            isRunning = true;
        }

        Thread t2 = new Thread(() -> {
            try {
                Thread.sleep(40000);
                channelCancelled(getServiceName());
            } catch (InterruptedException | IOException | InstrumentsException e) {
                logger.error("startReadFPS", e);
            }
        });
        t2.start();
    }

    public void stopReadFPS() {
        logger.info("stop to readFPS");
    }
}
