package com.xiao.ios.lockdown.lockdownService.instrument.channel;


import com.dd.plist.NSData;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;


public class ScreenshotChannel extends Channel {
    private static final Logger logger = LoggerFactory.getLogger(ScreenshotChannel.class);

    public ScreenshotChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    @Override
    public String getServiceName() {
        return Instruments.SERVICE.SCREENSHOT;
    }


    public byte[] getScreenshot() throws IOException, InstrumentsException {

        DTXMessage message = getDTXStream().invokeMethod("takeScreenshot", null, this.getChannelCode());

        logger.info("screenshotChannel getScreenshot dtx message = {}",message.toString());
        NSData data = (NSData) message.payloadObject;
        return data.bytes();
    }

}
