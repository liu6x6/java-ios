package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class LocationSimulationChannel extends Channel {

    private static final Logger logger = LoggerFactory.getLogger(LocationSimulationChannel.class);

    public LocationSimulationChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }


    @Override
    public String getServiceName() {
        return Instruments.SERVICE.LOCATION_SIMULATION;
    }


    public void stop() throws IOException, InstrumentsException {
        logger.debug("LocationSimulationChannel stop location simulation");
        getDTXStream().invokeMethod("stopLocationSimulation", null, getChannelCode());
    }

    public void setLoation(double latitude, double longitude) throws IOException, InstrumentsException {
        List arguments = new ArrayList();
        arguments.add(longitude);
        arguments.add(latitude);

        getDTXStream().invokeMethod("simulateLocationWithLatitude:longitude:", arguments, getChannelCode());

    }

}
