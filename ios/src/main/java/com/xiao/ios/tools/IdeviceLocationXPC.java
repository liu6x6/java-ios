package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.LocationSimulationChannel;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class IdeviceLocationXPC extends BaseDeviceTool {
    private static final Logger logger = LoggerFactory.getLogger(IdevicescreenshotXPC.class);
    private InstrumentsClient instrumentsClient;
    private LocationSimulationChannel simulationChannel;
    private RsdDevice rsdDevice;


    public IdeviceLocationXPC(RsdDevice rsdDevice) {
        super(rsdDevice);
        this.rsdDevice = rsdDevice;
        prepareDevice();

    }

    // put this kind to it's parent class?
    private void prepareInstrumentsClients() throws DeviceScreenLockException {
        logger.debug("Prepare instruments clients");
        try {
            this.rsdDevice = Entrance.getDeviceManager().get(deviceUDID);

            if(rsdDevice != null) {
                //iOS 17: get trusted tunnel rsd and get instrument service port
                if(rsdDevice.trustedRsd == null) {
                    logger.info("RsdDevice doesn't have trustedRsd.");
                    rsdDevice.connectTrustedRsd();
                    logger.info("RsdDevice connected. {}", this.rsdDevice);
                } else {
                    logger.info("RsdDevice = {}", this.rsdDevice);
                }
                var host = rsdDevice.trustedRsd.address;
                var port = rsdDevice.trustedRsd.getServicePort(Instruments.RSD_SERVICE_NAME);
                instrumentsClient = InstrumentsClient.create(device, host, port);
            } else {
                logger.debug("rsdDevice is null, will create new rsd device");
                instrumentsClient = InstrumentsClient.create(device);
            }
            instrumentsClient.startHandshake();
            simulationChannel = instrumentsClient.registerChannel(LocationSimulationChannel.class, Instruments.SERVICE.LOCATION_SIMULATION);

        } catch (IOException | InstrumentsException e) {
            logger.error("Could not start instrumentsClient!", e);
        }
    }


    public void setLocation(double latitude, double longitude) throws IOException, InstrumentsException, DeviceScreenLockException {
        prepareInstrumentsClients();
        simulationChannel.setLoation(latitude,longitude);
    }

    public void stop() throws IOException, InstrumentsException, DeviceScreenLockException {
        prepareInstrumentsClients();
        simulationChannel.stop();
    }
}
