package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.archive.NSError;
import com.xiao.ios.archive.NSMutableString;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ProcessControlChannel extends Channel {

    private static final Logger logger = LoggerFactory.getLogger(ProcessControlChannel.class);

    public ProcessControlChannel(DTXMessageStream stream, int channelCode) {
        super(stream, channelCode);
    }

    @Override
    public String getServiceName() {
        return Instruments.SERVICE.PROCESS_CONTROL;
    }

    public void killPid(int pid) throws IOException, InstrumentsException {
        // pid should be wrapped in a plist, if we put it in NSArray, it will be converted to NSNumber which will not be put in plist
        List<Object> arguments = new ArrayList<>();
        arguments.add(pid);
        DTXMessage message = getDTXStream().invokeMethod("killPid:", arguments, getChannelCode());
        logger.info("message = {}", message);
    }

    public int getPID(String bundleIdentifier) throws InstrumentsException, IOException {
        List<Object> arguments = new ArrayList<>();
        arguments.add(bundleIdentifier);
        DTXMessage message = getDTXStream().invokeMethod("processIdentifierForBundleIdentifier:", arguments, getChannelCode());
        if (message.payloadObject instanceof NSNumber) {
            return ((NSNumber) message.payloadObject).intValue();
        }
        ArrayList<Object> objects = (ArrayList<Object>) message.auxiliaryObjects;
        if (objects.size() >= 2) {
            // iOS 17 change this API
            var msg = objects.get(0).toString();
            logger.info("{}", msg);
            return (int) objects.get(1);
        }
        logger.error("Couldn't get pid for APP: {}", bundleIdentifier);
        return -1;
    }

    public void startObservingPid(int pid) throws InstrumentsException {
        List<Object> arguments = new ArrayList<>();
        arguments.add(pid);
        try {
            getDTXStream().invokeMethod("startObservingPid:", arguments, getChannelCode());
        } catch (Exception e) {
            throw new InstrumentsException(e.getMessage());
        }
    }

    // return pid
    public long launchSuspendedProcess(String appDevicePath, String bundleIdentifier, NSDictionary environment, NSArray arguments, NSDictionary options) throws InstrumentsException, IOException {
        logger.info("launch suspended process with appDevicePath = {}", appDevicePath);
        options.put("StartSuspendedKey",0);
        options.put("KillExisting",true);
        List<Object> argumentsObject = new ArrayList<>();
        argumentsObject.add("");
        argumentsObject.add(new NSMutableString(bundleIdentifier));
        argumentsObject.add(environment);
        argumentsObject.add(arguments);
        argumentsObject.add(options);

        DTXMessage message = getDTXStream().invokeMethod("launchSuspendedProcessWithDevicePath:bundleIdentifier:environment:arguments:options:", argumentsObject, getChannelCode());

        if (message.payloadObject instanceof NSDictionary && ((NSDictionary) message.payloadObject).containsKey("NSCode")) {
            // is NSError
            NSError error = new NSError((NSDictionary) message.payloadObject);
            NSString errorString = (NSString) error.getUserInfo().get(NSError.UserInfoKey.NS_LOCALIZED_DESCRIPTION);
            throw new InstrumentsException(errorString.getContent());
        }

        try {
            return ((NSNumber) message.payloadObject).longValue();
        } catch (ClassCastException exception) {
            throw new InstrumentsException("Can't launch app: " + bundleIdentifier);
        }
    }

    public void launchSuspendedProcess(String bundleIdentifier, NSDictionary environment, NSArray arguments) throws InstrumentsException, IOException {
        launchSuspendedProcess("", bundleIdentifier, environment, arguments, new NSDictionary());
    }

}
