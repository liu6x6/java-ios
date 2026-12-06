package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSNumber;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ControlChannel extends Channel {

    private static final Logger logger = LoggerFactory.getLogger(ControlChannel.class);
    private static final Map<String, Class<? extends Channel>> channelMapping = new HashMap<>();

    static {
        channelMapping.put(Instruments.SERVICE.PROCESS_CONTROL, ProcessControlChannel.class);
        channelMapping.put(Instruments.SERVICE.DEVICE_INFO, DeviceInfoChannel.class);
        channelMapping.put(Instruments.SERVICE.GRAPHICS_OPENGL,GraphicsOpenglChannel.class);
        channelMapping.put(Instruments.SERVICE.CONDITION_INDUCER,ConditionInducerChannel.class);
        channelMapping.put(Instruments.SERVICE.APPLICATION_LISTING,ApplicationListingChannel.class);
    }

    public ControlChannel(DTXMessageStream dtxMessageStream, int channelCode) {
        super(dtxMessageStream, channelCode);
    }

    public <T extends Channel> T requestChannel(Class<T> classOfT, String serviceID, int channelCode) throws InstrumentsException, IOException {

        List<Object> arguments = List.of(
                new NSNumber(channelCode),
                new NSString(serviceID)
        );
        getDTXStream().invokeMethod("_requestChannelWithCode:identifier:",arguments, InstrumentsClient.ChannelCode.CONTROL);

        try {
            return classOfT.getDeclaredConstructor(DTXMessageStream.class, int.class).newInstance(getDTXStream(), channelCode);
        } catch (Exception e) {
            throw new InstrumentsException(e);
        }
    }

    public <T extends Channel> T requestChannel(Class<T> classOfT, String serviceID, int channelCode,int identify) throws InstrumentsException, IOException {

        List<Object> arguments = List.of(
                new NSNumber(channelCode),
                new NSString(serviceID)
        );
        getDTXStream().invokeMethod("_requestChannelWithCode:identifier:",arguments, InstrumentsClient.ChannelCode.CONTROL,true,identify);

        try {
            return classOfT.getDeclaredConstructor(DTXMessageStream.class, int.class).newInstance(getDTXStream(), channelCode);
        } catch (Exception e) {
            throw new InstrumentsException(e);
        }
    }

    public void cancelChannel(int channelCode) {
        try {
            List<Object> arguments = List.of(channelCode);
            getDTXStream().invokeMethod("_channelCanceled:", arguments, getChannelCode());
        }
        catch (Exception e) {
            logger.debug("Failure during channel cancellation {}", e.getMessage());
        }
    }

    public void unregisterChannel(int channelCode) throws IOException, InstrumentsException {
        List<Object> arguments = List.of(channelCode);
        getDTXStream().invokeMethod("_unregisterChannel:", arguments, getChannelCode());
    }
}
