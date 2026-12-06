package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.Channel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ProcessControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.EOFException;
import java.util.Arrays;


// TBD currently only iOS14
public class InstrumentsClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(InstrumentsClient.class);
    private static final int CONTROL_CHANNEL_CODE = 0;

    public static final class ChannelCode {
        private ChannelCode() {}
        public static final int CONTROL = 0;
        public static final int PROCESS_CONTROL = 1;
        public static final int ACTIVITY_TRACE_TAP = 2;
        public static final int DEVICE_INFO = 3;
        public static final int GRAPHIC = 4;
        public final static int Screenshot = 8;
    }

    protected ControlChannel controlChannel; // ChannelCode is 0
    protected ProcessControlChannel processControlChannel;

    private final DTXMessageStream stream;
    private int channelCode = 0;

    private InstrumentsClient(LockdownClient lockdownClient) {
        super(lockdownClient);
        stream = new DTXMessageStream(getLockdownStream());
        controlChannel = new ControlChannel(stream, CONTROL_CHANNEL_CODE);
    }

    private InstrumentsClient(LockdownStream lockdownStream) {
        super(lockdownStream);
        stream = new DTXMessageStream(getLockdownStream());
        controlChannel = new ControlChannel(stream, CONTROL_CHANNEL_CODE);
    }

    // for iOS 17 need rsd to create the new client
    // for iOS 17 should have no muxdClient
    // we need a rsd client
    public static InstrumentsClient create(MuxdDeviceInfos device, String host, int port) throws RemoteServiceConnectionException {
        logger.info("Creating RSD lockdown stream to {}", device.getUDID());
        LockdownStream rsdLockdownStream = RSDClient.createRSDLockdownStream(host, port, "InstrumentsClient");
        return new InstrumentsClient(rsdLockdownStream);
    }


    public static InstrumentsClient create(RsdDevice rsdDevice) throws IOException {
        logger.info("Creating RSD InstrumentsClient", rsdDevice.getDeviceUDID());
        var host = rsdDevice.trustedRsd.address;
        var port = rsdDevice.trustedRsd.getServicePort(Instruments.RSD_SERVICE_NAME);

        LockdownStream rsdLockdownStream = RSDClient.createRSDLockdownStream(host, port, "InstrumentsClient");
        return new InstrumentsClient(rsdLockdownStream);
    }


    public static InstrumentsClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient lockdownClient = LockdownClient.connectService(device, getServiceName(device),muxdClient);
        return new InstrumentsClient(lockdownClient);
    }

    public static InstrumentsClient create(MuxdDeviceInfos device) throws DeviceScreenLockException {
        return create(device, MuxdDeviceClientFactory.create(device.getUDID(), "InstrumentsClient"));
    }

    private static String getServiceName(MuxdDeviceInfos device) {
        return isIosBiggerThan14(device) ? Instruments.SERVICE_NAME_IOS_14 : Instruments.SERVICE_NAME;
    }

    public void startHandshake() throws InstrumentsException {
        if (getVersion()!=null && (!requiresSSL() || getVersion().getMajor() <= 13)) {
            stream.getRawStream().bypassSSL(true);
        }

        try {
           notifyOfPublishedCapabilities();
        } catch (IOException e) {
           throw new InstrumentsException("Couldn't startHandshake1", e);
        } catch (InstrumentsException e) {
           throw new InstrumentsException("Couldn't startHandshake2", e);
        }
    }

    private boolean requiresSSL() {
        return getServiceName().equals(Instruments.SERVICE_NAME_IOS_14);
    }

    public ControlChannel getControlChannel() {
        return controlChannel;
    }

    public <T extends Channel> T registerChannel (Class<T> classOfT, String serviceName) throws IOException, InstrumentsException {
        return controlChannel.requestChannel(classOfT,serviceName, ++ this.channelCode);
    }

    public void notifyOfPublishedCapabilities() throws IOException, InstrumentsException {
        NSDictionary capabilities = new NSDictionary();
        capabilities.put("com.apple.private.DTXBlockCompression", 2);
        capabilities.put("com.apple.private.DTXConnection", 1);
        NSArray arguments = new NSArray(capabilities);

        stream.invokeNoReplyMethod("_notifyOfPublishedCapabilities:", Arrays.asList(arguments.getArray()), CONTROL_CHANNEL_CODE);
        if (stream.readDTXMessage() == null) {
            throw new EOFException("DTX connection closed during Instruments capability handshake");
        }
    }

    // Notice!!
    // Instrument needs to call this after connection While TestManager doesn't need this call
    // We need to get bypassSSL before iOS 14.0
    public DTXMessage readNotifyOfPublishedCapabilities() throws IOException, InstrumentsException {
        return this.stream.readDTXMessage();
    }

    public static String getServiceName() {
        return Instruments.SERVICE_NAME_IOS_14;
    }

    public DTXMessageStream getStream() {
        return stream;
    }

    public void stop() { // init method
    }
}
