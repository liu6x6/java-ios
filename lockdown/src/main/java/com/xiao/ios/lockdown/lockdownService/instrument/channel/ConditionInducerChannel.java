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
import java.util.Arrays;
import java.util.List;

public class ConditionInducerChannel extends Channel {
    public ConditionInducerChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    private static final Logger logger = LoggerFactory.getLogger(ConditionInducerChannel.class);


    @Override
    public String getServiceName() {
        return Instruments.SERVICE.CONDITION_INDUCER;
    }


    // only support >= iOS12
    public void getConditionInducer() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("availableConditionInducers", null, this.getChannelCode());
        if (message.payloadObject instanceof NSDictionary && ((NSDictionary) message.payloadObject).containsKey("NSCode")) {
            // is NSError
            NSError error = new NSError((NSDictionary) message.payloadObject);
            NSString errorString = (NSString) error.getUserInfo().get(NSError.UserInfoKey.NS_LOCALIZED_DESCRIPTION);
            logger.error("Failed call selector availableStatistics, error = {}",errorString);
            throw new InstrumentsException(errorString.getContent());
        }

        logger.info(message.toString());


    }

    public void setConditionInducer(String conditionIdentifier,String profileIdentifier) throws IOException, InstrumentsException {
        List arguments = Arrays.asList(conditionIdentifier,profileIdentifier);

        DTXMessage message = getDTXStream().invokeMethod("enableConditionWithIdentifier:profileIdentifier:", arguments, this.getChannelCode());
        logger.info(message.toString());
    }

    public void disableConditionInducer() throws IOException, InstrumentsException {

        DTXMessage message = getDTXStream().invokeMethod("disableActiveCondition", null, this.getChannelCode());
        logger.info(message.toString());
    }

}
