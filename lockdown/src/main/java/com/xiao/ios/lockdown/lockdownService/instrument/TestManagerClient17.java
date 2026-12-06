package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.XCTestManagerIDEInterfaceChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.XCTestManagerIDEInterfaceChannel2;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessageHeader;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTCapabilities;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestConfiguration17;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import com.xiao.ios.remote.RsdDeviceRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.UUID;
import java.util.List;


// iOS17 TestManagerClient
public class TestManagerClient17 extends BaseLockdownClient {

    private static final String RSD_SERVICE_NAME = "com.apple.dt.testmanagerd.remote";

    private static final int CONTROL_CHANNEL_CODE = 0;

    private final DTXMessageStream dtxMessageStream;
    private final ControlChannel controlChannel; // ChannelCode is 0
    private final MuxdDeviceInfos muxdDevice;

    private static final Logger logger = LoggerFactory.getLogger(TestManagerClient17.class);

    private XCTestManagerIDEInterfaceChannel channel;

    private XCTestManagerIDEInterfaceChannel2 channel2;

    XCTestConfiguration17 testConfiguration;


    public TestManagerClient17(MuxdDeviceInfos device, LockdownClient lockdownClient) {
        super(lockdownClient);
        dtxMessageStream = new DTXMessageStream(getLockdownStream());
        controlChannel = new ControlChannel(dtxMessageStream, CONTROL_CHANNEL_CODE);
        muxdDevice = device;
    }

    // iOS17 only
    public TestManagerClient17(MuxdDeviceInfos device, LockdownStream lockdownStream) {
        super(lockdownStream);
        dtxMessageStream = new DTXMessageStream(getLockdownStream());
        controlChannel = new ControlChannel(dtxMessageStream, CONTROL_CHANNEL_CODE);
        muxdDevice = device;

    }


    // better to put the channel inside the TMC
    public void createDefaultChannel() throws IOException, InstrumentsException {
        channel = controlChannel.requestChannel(
                XCTestManagerIDEInterfaceChannel.class,
                XCTestManagerIDEInterfaceChannel.SERVICE_NAME,
                XCTestManagerIDEInterfaceChannel.CHANNEL_CODE,
                5);

    }

    // this channel should always be -1
    // as the server will send request channel to local
    public void forRequestChannel() throws IOException, InstrumentsException {

        logger.info("wait for the request channel for TM1");
        DTXMessage message1 = dtxMessageStream.readDTXMessage();
        // maybe do not need do anything?
        logger.info("read dtx message1");

        dtxMessageStream.readDTXMessage();
        logger.info("read dtx message2");
        // need sendback an empty DTX message here?

        DTXMessage reply = DTXMessage.createEmptyDtxMessage();
        int conversationIndex =  message1.rawMessageHeader.conversationIndex + 1;

        DTXMessageHeader header = DTXMessageHeader.createEmpty();
        header.identifier =  message1.rawMessageHeader.identifier;
        header.conversationIndex = conversationIndex;
        header.channelCode = message1.rawMessageHeader.channelCode;
        reply.rawMessageHeader = header;
        dtxMessageStream.sendDTXMessage(reply);

    }

    public void setTestConfiguration(XCTestConfiguration17 testConfiguration) {
        this.testConfiguration = testConfiguration;
    }

    public void waitSomeLogMessages() throws IOException, InstrumentsException {

        logger.info("wait for the another 2  _XCT_logDebugMessage messages from device");

        int count = 5;
        while (count > 0) {
            logger.info("read dtx message {}", count);

            DTXMessage message = dtxMessageStream.readDTXMessage();
            // maybe do not need do anything?

            if (message.rawMessageHeader.expectsReply == 1) {
                DTXMessage reply = getAckDTXMessage(message);
                dtxMessageStream.sendDTXMessage(reply);

            }
            count -- ;
        }

    }

    public DTXMessage getAckDTXMessage(DTXMessage message){
        if (message.payloadObject.toString().equalsIgnoreCase("_XCT_testRunnerReadyWithCapabilities:")){
            DTXMessage dtxMessage1 = message.responseMessage(this.testConfiguration);
            return dtxMessage1;
        }

       return getAckDTXMessage(message.rawMessageHeader.conversationIndex,message.rawMessageHeader.identifier,message.rawMessageHeader.channelCode);
    }

    public DTXMessage getAckDTXMessage(int conversationIndex,int identifier,int channelCode) {
        DTXMessage reply = DTXMessage.createEmptyDtxMessage();

        DTXMessageHeader header2 = DTXMessageHeader.createEmpty();
        header2.identifier = identifier;
        header2.conversationIndex = conversationIndex + 1;
        header2.channelCode = channelCode;
        reply.rawMessageHeader = header2;

        return reply;
    }

    public void send_XCT_testRunnerReadyWithCapabilities_reply(XCTestConfiguration17 testConfiguration) throws IOException {
        DTXMessage dtxMessage1 = new DTXMessage(testConfiguration);

        dtxMessageStream.sendDTXMessage(dtxMessage1);
    }

    private boolean isRunning = true;
    // will keep to receive dtx message from device
    public void dispatchMessages() throws InterruptedException {

        Thread t = new Thread(() -> {
            while (isRunning) {
                DTXMessage message = null;
                try {
                    message = dtxMessageStream.readDTXMessage();
//                    logger.info("read dtx message = {}",message);

                    NSObject method = message.payloadObject;
                    logger.error("get message selector = {}",method);
                    if ( method.toString().equalsIgnoreCase("_XCT_logDebugMessage:")
                            ||( message.selector != null && message.selector.equalsIgnoreCase("_XCT_logDebugMessage:"))){
                        logger.info("got a _XCT_logDebugMessage");
                        String first = message.auxiliaryObjects.get(0).toString();
                        logger.info("message.auxiliaryObjects.first = \n{}",first);
//                        if (first.contains("Notifying test runner ready")) {
//                            startExecutingTestPlanWithProtocolVersion();
//                        }

                    }
                    else if (method.toString().equalsIgnoreCase("_XCT_testRunnerReadyWithCapabilities:")){
                        DTXMessage dtxMessage1 = message.responseMessage(testConfiguration);
                        // read another one?
//                       DTXMessage message3 = dtxMessageStream.readDTXMessage();
                        logger.info("sending _XCT_testRunnerReadyWithCapabilities response");

                        dtxMessageStream.sendDTXMessage(dtxMessage1);
                        continue;
                    } else {
                        logger.info("other DTXmessage");
                    }


                    if (message.rawMessageHeader.expectsReply == 1) {
                        DTXMessage reply = DTXMessage.createEmptyDtxMessage();
                        int conversationIndex =  message.rawMessageHeader.conversationIndex + 1;
                        DTXMessageHeader header = DTXMessageHeader.createEmpty();
                        header.expectsReply = 0;
                        header.identifier =  message.rawMessageHeader.identifier;
                        header.conversationIndex = conversationIndex;
                        header.channelCode = 1;
                        reply.rawMessageHeader = header;
                        dtxMessageStream.sendDTXMessage(reply);

                    } else {
                        logger.info("this dtx message is not expect a reply");
                    }


                } catch (IOException | RuntimeException | InstrumentsException e) {
                    logger.error("could not dispatch DTX Messages !!!",e);
                }

            }
        });
       t.start();

       t.join();
    }

    public void startExecutingTestPlanWithProtocolVersion() throws IOException, InstrumentsException {
        channel.startExecutingTestPlanWithProtocolVersion(XCTestManagerIDEInterfaceChannel2.PROTOCOL_VERSION);
    }

    public static TestManagerClient17 create(MuxdDeviceInfos device, String host, int port)  {
        try {
            return new TestManagerClient17(device, RSDClient.createRSDLockdownStream(host, port, "TestManagerClient"));
        } catch (RemoteServiceConnectionException e) {
            RsdDeviceRegistry.remove(device.getUDID());
            logger.error("Could not connect to the RSD {}",device.getUDID());
            throw new RuntimeException(e);
        }
    }

    // for iOS17
    public static TestManagerClient17 create(MuxdDeviceInfos device, RsdDevice rsdDevice) throws IOException {
        logger.info("Creating RSD TestManagerClient", rsdDevice.getDeviceUDID());
        var host = rsdDevice.trustedRsd.address;
        var port = rsdDevice.trustedRsd.getServicePort(RSD_SERVICE_NAME);

        LockdownStream rsdLockdownStream = RSDClient.createRSDLockdownStream(rsdDevice.deviceUDID,host, port, "InstrumentsClient",true);
        return new TestManagerClient17(device,rsdLockdownStream);
    }


    //  instead it need wait for the request on the channel 0
    public void startHandshake() throws IOException, InstrumentsException {
        DTXMessage message = dtxMessageStream.readDTXMessage();


    }


    public ControlChannel getControlChannel() {
        return controlChannel;
    }

    public DTXMessageStream getDtxMessageStream() {
        return dtxMessageStream;
    }


    public void notifyOfPublishedCapabilities() throws IOException, InstrumentsException {
        NSDictionary capabilities = new NSDictionary();
        capabilities.put("com.apple.private.DTXBlockCompression", 2);
        capabilities.put("com.apple.private.DTXConnection", 1);

        List<Object> arguments = List.of(capabilities);

        dtxMessageStream.invokeNoReplyMethod("_notifyOfPublishedCapabilities:", arguments, CONTROL_CHANNEL_CODE);

        var t = ((Runnable) () -> {
            DTXMessage x = null;
            try {
                x = dtxMessageStream.readDTXMessage();
            } catch (IOException | InstrumentsException e) {
                logger.error("Detected exception: ", e);
            }
            logger.debug("[TM17] Get dtx message: {}", x);
        });
       t.run();
    }

    //
    public void initiateSessionWithIdentifierAndCaps(UUID uuid,XCTCapabilities localCapabilities) throws IOException, InstrumentsException {
        channel.initiateSessionWithIdentifierAndCaps(localCapabilities,uuid);
    }

    public void initiateControlSessionWithCapabilities(XCTCapabilities localCapabilities) throws IOException, InstrumentsException {
        channel.initiateControlSessionWithCapabilities(localCapabilities);
    }

    public void authorizeTestSessionWithProcessID(long pid) throws IOException, InstrumentsException {
       boolean returnValue = channel.authorizeTestSession(pid);
       logger.info("authorizeTestSessionWithProcessID: {} result = {}",pid,returnValue);
    }

    @Override
    public void close() throws IOException {
        super.close();
        isRunning = false;
    }
}
