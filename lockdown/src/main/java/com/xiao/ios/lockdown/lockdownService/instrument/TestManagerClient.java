package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.List;


// TBD need get OS version first
public class TestManagerClient extends BaseLockdownClient {

    private static final String SERVICE_NAME = "com.apple.testmanagerd.lockdown";
    private static final String SERVICE_NAME_IOS_14 = SERVICE_NAME + ".secure";
    private static final String RSD_SERVICE_NAME = "com.apple.dt.testmanagerd.remote";

    private static final int CONTROL_CHANNEL_CODE = 0;

    private final DTXMessageStream dtxMessageStream;
    private final ControlChannel controlChannel; // ChannelCode is 0
    private final MuxdDeviceInfos muxdDevice;

    private static final Logger logger = LoggerFactory.getLogger(TestManagerClient.class);

    public TestManagerClient(MuxdDeviceInfos device, LockdownClient lockdownClient) {
        super(lockdownClient);

        dtxMessageStream = new DTXMessageStream(getLockdownStream());
        controlChannel = new ControlChannel(dtxMessageStream, CONTROL_CHANNEL_CODE);
        muxdDevice = device;
    }

    // iOS17 only
    public TestManagerClient(MuxdDeviceInfos device, LockdownStream lockdownStream) {
        super(lockdownStream);
        dtxMessageStream = new DTXMessageStream(getLockdownStream());
        controlChannel = new ControlChannel(dtxMessageStream, CONTROL_CHANNEL_CODE);
        muxdDevice = device;
    }

    public static TestManagerClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        String serviceName = getServiceName(device);
        return new TestManagerClient(device, LockdownClient.connectService(device, serviceName,muxdClient));
    }

    public static TestManagerClient create(MuxdDeviceInfos device, String host, int port)  {
        try {
            return new TestManagerClient(device, RSDClient.createRSDLockdownStream(host, port, "TestManagerClient"));
        } catch (RemoteServiceConnectionException e) {
            logger.error("RemoteServiceConnectionException caught!", e);
            throw new RuntimeException(e);
        }
    }

    // for iOS17
    public static TestManagerClient create(MuxdDeviceInfos device, RsdDevice rsdDevice) throws IOException {
        logger.info("Creating RSD TestManagerClient", rsdDevice.getDeviceUDID());
        var host = rsdDevice.trustedRsd.address;
        var port = rsdDevice.trustedRsd.getServicePort(RSD_SERVICE_NAME);

        LockdownStream rsdLockdownStream = RSDClient.createRSDLockdownStream(rsdDevice.deviceUDID,host, port, "InstrumentsClient",true);
        return new TestManagerClient(device,rsdLockdownStream);
    }

    private static String getServiceName(MuxdDeviceInfos device) {
        return isIosBiggerThan14(device) ? SERVICE_NAME_IOS_14 : SERVICE_NAME;
    }

    public void startHandshake() {
        if (!requiresSSL()) {
            dtxMessageStream.getRawStream().bypassSSL(true);
        }
        try {
            notifyOfPublishedCapabilities();
        } catch (IOException | InstrumentsException e) {
            logger.error("Face handshake exception", e);
        }
    }

    private boolean requiresSSL() {
        return isIosBiggerThan14(muxdDevice);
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
            logger.debug("[TM] Get dtx message: {}", x);
        });
       t.run();
    }
}
