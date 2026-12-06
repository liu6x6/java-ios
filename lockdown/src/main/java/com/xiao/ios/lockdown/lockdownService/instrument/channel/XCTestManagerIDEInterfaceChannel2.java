package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;

import java.io.IOException;
import java.util.List;

public class XCTestManagerIDEInterfaceChannel2 extends Channel {

    public static final String SERVICE_NAME = "_IDE_startExecutingTestPlanWithProtocolVersion";
    public static final int CHANNEL_CODE = -1;
    public static final long PROTOCOL_VERSION = 36;



    @Override
    public int getChannelCode() {
        return CHANNEL_CODE;
    }

    public XCTestManagerIDEInterfaceChannel2(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }


    public void  startExecutingTestPlanWithProtocolVersion(int version) throws IOException, InstrumentsException {
       List arguments = List.of(
               version
        );
        getDTXStream().invokeMethod("_IDE_startExecutingTestPlanWithProtocolVersion:", arguments, getChannelCode());
    }
}
