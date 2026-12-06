package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSArray;
import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.archive.NSUUID;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTCapabilities;
import org.osgi.framework.Version;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class XCTestManagerIDEInterfaceChannel extends Channel {

    private static final int PROTOCOL_VERSION_BELOW_AND_EQUAL_IOS_12 = 29;
    public static final int PROTOCOL_VERSION_ABOVE_IOS_12 = 30;

    public static final String SERVICE_NAME = "dtxproxy:XCTestManager_IDEInterface:XCTestManager_DaemonConnectionInterface";
    public static final int CHANNEL_CODE = 1;

    public static final int GOLBLE_CHANNEL_CODE = 5;

    public XCTestManagerIDEInterfaceChannel(DTXMessageStream messageStream, int channelCode) {
        super(messageStream, channelCode);
    }

    public static int getProtocolVersion(Version iosVersion) {
        if (iosVersion.getMajor() <= 12) {
            return PROTOCOL_VERSION_BELOW_AND_EQUAL_IOS_12;
        } else {
            return PROTOCOL_VERSION_ABOVE_IOS_12;
        }
    }

    public void initiateControlSessionForTestProcess(int testProcessId, int protocolVersion) throws IOException, InstrumentsException {
        List<Object> arguments  = Arrays.asList(testProcessId,protocolVersion);
        getDTXStream().invokeMethod("_IDE_initiateControlSessionForTestProcessID:protocolVersion:", arguments, getChannelCode());
    }

    public void initiateControlSession(int protocolVersion) throws IOException, InstrumentsException {
        List arguments = List.of(
        protocolVersion
        );

        getDTXStream().invokeMethod("_IDE_initiateControlSessionWithProtocolVersion:", arguments, getChannelCode());
    }

    public void authorizeTestSession(int processId) throws InstrumentsException, IOException {
        List arguments = List.of(
                processId
        );
        getDTXStream().invokeMethod("_IDE_authorizeTestSessionWithProcessID:", arguments, getChannelCode());
    }

    public boolean authorizeTestSession(long processId) throws InstrumentsException, IOException {
        List arguments = List.of(
                processId
        );
        DTXMessage message =  getDTXStream().invokeMethod("_IDE_authorizeTestSessionWithProcessID:", arguments, getChannelCode());
        NSNumber data = (NSNumber) message.payloadObject;
        //TODO if it's not NSNumber then better throw excption
//        NSNumber nsNumber = (NSNumber) data.get(0);
        return data.boolValue();

    }

    public void initiateSession(UUID sessionId, String clientId, String path, int protocolVersion) throws InstrumentsException, IOException {
        List<Object> arguments = new ArrayList<>();
        arguments.add(new NSUUID(sessionId));
        arguments.add(clientId);
        arguments.add(path); // /Applications/Xcode.app/Contents/Developer/usr/bin/xcodebuild
        arguments.add(protocolVersion);
        getDTXStream().invokeMethod("_IDE_initiateSessionWithIdentifier:forClient:atPath:protocolVersion:", arguments, getChannelCode());
    }

    public void initiateSessionWithIdentifierAndCaps(XCTCapabilities capabilites, UUID uuid) throws InstrumentsException, IOException {
        List arguments = List.of(
                new NSUUID(uuid),
                capabilites
        );

        getDTXStream().invokeMethod("_IDE_initiateSessionWithIdentifier:capabilities:", arguments, getChannelCode(),true,1);
    }

    public void initiateControlSessionWithCapabilities(XCTCapabilities capabilites) throws IOException, InstrumentsException {
        List arguments = List.of(
                capabilites
        );

        getDTXStream().invokeMethod("_IDE_initiateControlSessionWithCapabilities:", arguments, getChannelCode(),true,1);
    }

    public void startExecutingTestPlan(int protocolVersion) throws IOException, InstrumentsException {
        List<Object> arguments = List.of(protocolVersion);
        getDTXStream().invokeMethod("_IDE_startExecutingTestPlanWithProtocolVersion:", arguments, getChannelCode());
    }

    public void collectNewCrashReportsIn(NSArray directories, NSArray matchingProcessNames) throws IOException, InstrumentsException {
        List<Object> arguments = new ArrayList<>(2);
        arguments.add(directories);
        arguments.add(matchingProcessNames);
        getDTXStream().invokeMethod("_IDE_collectNewCrashReportsInDirectories:matchingProcessNames:", arguments, getChannelCode());
    }

    public void testBundleReady(int protocolVersion, int minimumVersion) throws IOException, InstrumentsException {
        List<Object> arguments = new ArrayList<>();
        arguments.add(protocolVersion);
        arguments.add(minimumVersion);
        getDTXStream().invokeMethod("_XCT_testBundleReadyWithProtocolVersion:minimumVersion:", arguments, getChannelCode());
    }

    public void startExecutingTestPlanWithProtocolVersion(long version) throws IOException, InstrumentsException {
        List arguments = List.of(
                version
        );
        getDTXStream().invokeMethod("_IDE_startExecutingTestPlanWithProtocolVersion:", arguments, -1,1);
    }

}
