package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ScreenshotChannel;

import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.util.Base64;


public class IdevicescreenshotXPC extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(IdevicescreenshotXPC.class);
    private static final int RECEIVE_TIMEOUT = 30 * 1000;
    private InstrumentsClient instrumentsClient;
    private ScreenshotChannel screenshotChannel;
    private RsdDevice rsdDevice;


    public IdevicescreenshotXPC(String deviceUDID) {
        super(deviceUDID);
        prepareDevice();
    }

    // put this kind to it's parent class?
    private void prepareInstrumentsClients() throws DeviceScreenLockException, IOException, InstrumentsException {
        logger.debug("Prepare instruments clients");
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
        instrumentsClient.getStream().getRawStream().getSocket().setSoTimeout(RECEIVE_TIMEOUT);
        instrumentsClient.startHandshake();
        screenshotChannel = instrumentsClient.getControlChannel().requestChannel(ScreenshotChannel.class, Instruments.SERVICE.SCREENSHOT, InstrumentsClient.ChannelCode.Screenshot);
    }


    public byte[] takeScreenshot() throws DeviceScreenLockException, IOException, InstrumentsException {
        try (IdevicescreenshotXPC screenshot = this) {
            try {
                prepareInstrumentsClients();
                return screenshotChannel.getScreenshot();
            } catch (IOException | InstrumentsException e) {
                // Closing the connection releases channels without waiting for a reply on a broken tunnel.
                screenshotChannel = null;
                throw e;
            }
        }

    }

    public String takeScreenshotByBase64() throws DeviceScreenLockException, IOException, InstrumentsException {
        byte[] data = takeScreenshot();
        return Base64.getEncoder().encodeToString(data);
    }

    @Override
    public void close() throws IOException {
        logger.debug("IdevicescreenshotXPC close!");
        InstrumentsClient client = instrumentsClient;
        ScreenshotChannel channel = screenshotChannel;
        instrumentsClient = null;
        screenshotChannel = null;
        try {
            if (client != null) {
                try {
                    if (channel != null) {
                        client.getControlChannel().cancelChannel(channel.getChannelCode());
                    }
                } finally {
                    client.close();
                }
            }
        } finally {
            super.close();
        }
    }
}
