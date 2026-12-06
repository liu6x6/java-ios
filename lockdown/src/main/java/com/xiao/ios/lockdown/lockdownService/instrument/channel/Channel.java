package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSString;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import java.io.Closeable;

public class Channel implements Closeable {

    private final DTXMessageStream dtxStream;
    private int channelCode = 0;
    private static final Logger logger = LoggerFactory.getLogger(Channel.class);


    public Channel(DTXMessageStream dtxStream, int channelCode) {
        this.dtxStream = dtxStream;
        this.channelCode = channelCode;

    }

    public int getChannelCode() {
        return channelCode;
    }

    public String getServiceName() {
        return null;
    }

    public DTXMessageStream getDTXStream() {
        return dtxStream;
    }

    public void channelCancelled(String serviceName) throws IOException, InstrumentsException {
        List arguments = new ArrayList();
        arguments.add(new NSString(serviceName));
        DTXMessage message = getDTXStream().invokeMethod("_channelCanceled:", arguments, getChannelCode());

        logger.info("channelCancelled = {}", serviceName);
    }

    @Override
    public void close() throws IOException {
        dtxStream.getRawStream().close();
    }
}
