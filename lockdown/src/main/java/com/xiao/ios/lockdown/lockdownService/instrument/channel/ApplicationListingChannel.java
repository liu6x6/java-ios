package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSArray;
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

public class ApplicationListingChannel extends Channel {

    public ApplicationListingChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    private static final Logger logger = LoggerFactory.getLogger(ApplicationListingChannel.class);


    @Override
    public String getServiceName() {
        return Instruments.SERVICE.APPLICATION_LISTING;
    }

    public String getAPPName(String bundleId) throws IOException, InstrumentsException {
        NSArray resp = getInstalledApplicationsMatching("");
        for (Object item : resp.getArray()) {
            NSDictionary app = (NSDictionary) item;
            if (app.get("CFBundleIdentifier").toString().equalsIgnoreCase(bundleId)){
                return app.get("ExecutableName").toString();
            }

        }
        // throw Exception for could not get the app name
        return "";
    }

    public NSArray getInstalledApplicationsMatching(String token) throws IOException, InstrumentsException {
        logger.info("getInstalledApplicationsMatching with token = {}", token);
        NSDictionary dictionary = new NSDictionary();
        List<Object> arguments = Arrays.asList(dictionary, "");

        DTXMessage message = getDTXStream().invokeMethod("installedApplicationsMatching:registerUpdateToken", arguments, this.getChannelCode());
        if (message.payloadObject instanceof NSDictionary && ((NSDictionary) message.payloadObject).containsKey("NSCode")) {
            // is NSError
            NSError error = new NSError((NSDictionary) message.payloadObject);
            NSString errorString = (NSString) error.getUserInfo().get(NSError.UserInfoKey.NS_LOCALIZED_DESCRIPTION);
            logger.error("Failed call selector availableStatistics, error = {}",errorString);
            throw new InstrumentsException(errorString.getContent());
        }
        assert message.payloadObject instanceof NSArray;
        return (NSArray) message.payloadObject;
    }

    public void setConditionInducer(String conditionIdentifier,String profileIdentifier) throws IOException, InstrumentsException {
        List<Object> arguments = Arrays.asList(conditionIdentifier,profileIdentifier);
        getDTXStream().invokeMethod("enableConditionWithIdentifier:profileIdentifier:", arguments, this.getChannelCode());
    }

    public void disableConditionInducer() throws IOException, InstrumentsException {
        getDTXStream().invokeMethod("disableActiveCondition", null, this.getChannelCode());
    }
}
