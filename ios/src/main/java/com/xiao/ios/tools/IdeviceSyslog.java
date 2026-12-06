package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.syslog.SyslogLockdownClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;

public class IdeviceSyslog extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(IdeviceSyslog.class);
    private  SyslogLockdownClient syslogClient;
    private boolean useRsd ;

    public IdeviceSyslog(String deviceUDID) throws DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        syslogClient = SyslogLockdownClient.create(device, muxdClient);
        addServiceClient(syslogClient);
    }

    public IdeviceSyslog(RsdDevice rsdDevice) throws IOException {
        super(rsdDevice);
        this.useRsd = true;
        prepareDevice();
        syslogClient = SyslogLockdownClient.create(device,rsdDevice);
        addServiceClient(syslogClient);

    }



    public void writeToFile(String fileName) throws IOException {
        syslogClient.writeToLogFile(fileName);
    }

    public void start() throws IOException {
        syslogClient.startCapturing();
    }

    public void start(OutputStream outputStream) throws IOException {
        syslogClient.startCapturing(outputStream);
    }

    public InputStream collectInputStream() {
        return syslogClient.getInputStream();
    }

    public static void main(String[] args) throws IOException, DeviceScreenLockException {
        var deviceId = "";
        try (IdeviceSyslog ideviceSyslog = new IdeviceSyslog(deviceId)) {
            ideviceSyslog.start(new OutputStream() {
                @Override
                public void write(int b) { // ignore
                }

                @Override
                public void write(byte[] b, int off, int len) {
                    logger.debug(new String(b, StandardCharsets.UTF_8));
                }
            });
        }
    }
}
