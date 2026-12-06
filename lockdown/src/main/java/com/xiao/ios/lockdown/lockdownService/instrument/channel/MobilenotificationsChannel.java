package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MobilenotificationsChannel extends Channel {
    private static final Logger logger = LoggerFactory.getLogger(MobilenotificationsChannel.class);

    private boolean isRunning = false;

    public MobilenotificationsChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    @Override
    public String getServiceName() {
        return Instruments.SERVICE.MOBILE_NOTIFICATIONS;
    }


    public void startReadMobileNotification() throws IOException, InstrumentsException {
        logger.info("start to read MobileNotification");
        if (isRunning == false) {
            setApplicationStateNotification(true);
            isRunning = true;
        }
    }

    public void stop() throws IOException, InstrumentsException {
        logger.info("stop");

        setApplicationStateNotification(false);
    }

    private void setApplicationStateNotification(boolean enable) throws IOException, InstrumentsException {
        List arguments = new ArrayList();
        arguments.add(enable);
        DTXMessage message = getDTXStream().invokeMethod("setApplicationStateNotificationsEnabled:", arguments, this.getChannelCode());
        logger.info(message.toString());
    }

}
