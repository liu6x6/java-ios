package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class EnergyMonitorChannel extends Channel {
    private static final Logger logger = LoggerFactory.getLogger(EnergyMonitorChannel.class);
    private boolean isRunning = false;

    public int [] pidList; // need set the PidList

    public EnergyMonitorChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }



    @Override
    public String getServiceName() {
        return Instruments.SERVICE.XCODE_ENERGY;
    }


    public void start() throws IOException, InstrumentsException {

        List arguments =  Arrays.asList(pidList);

        DTXMessage message = getDTXStream().invokeMethod("stopSamplingForPIDs_:", arguments, this.getChannelCode());

        logger.info("EnergyMonitorChannel stop dtx message0 = {}",message.toString());

        DTXMessage message1 = getDTXStream().invokeMethod("startSamplingForPIDs_:", arguments, this.getChannelCode());

        logger.info("EnergyMonitorChannel start dtx message1 = {}",message1.toString());

        isRunning = true;

    }

    public void stop() throws IOException, InstrumentsException {
        List arguments =  Arrays.asList(pidList);
        DTXMessage message = getDTXStream().invokeMethod("stopSamplingForPIDs_:", arguments, this.getChannelCode());

        logger.info("EnergyMonitorChannel stop dtx message = {}",message.toString());
        isRunning = false;
    }

    public void getSample() throws IOException, InstrumentsException {
        List arguments =  Arrays.asList(pidList);
        DTXMessage message = getDTXStream().invokeMethod("sampleAttributes_forPIDs_:", arguments, this.getChannelCode());

        logger.info("EnergyMonitorChannel getSample dtx message = {}",message.toString());

    }
}
