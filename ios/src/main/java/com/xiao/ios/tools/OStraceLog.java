package com.xiao.ios.tools;

import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.ostrace.OSTraceLockdownClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public class OStraceLog extends BaseDeviceTool {


    private static final Logger logger = LoggerFactory.getLogger(OStraceLog.class);
    private OSTraceLockdownClient osTraceLockdownClient;
    private boolean useRsd;

    public OStraceLog(String deviceUDID) throws DeviceScreenLockException {
        super(deviceUDID);
        prepareDevice();
        osTraceLockdownClient = OSTraceLockdownClient.create(device, muxdClient);
        addServiceClient(osTraceLockdownClient);
    }

    public OStraceLog(RsdDevice rsdDevice) throws IOException {
        super(rsdDevice);
        this.useRsd = true;
        prepareDevice();
        osTraceLockdownClient = OSTraceLockdownClient.create(device,rsdDevice);
        addServiceClient(osTraceLockdownClient);

    }

    public void writeToFile(String fileName) throws IOException {
        osTraceLockdownClient.writeToLogFile(fileName);
    }

    public void start() throws IOException, DeviceScreenLockException, LockdownException {
        osTraceLockdownClient.start(null);
    }

    public void start(OutputStream outputStream) throws IOException, DeviceScreenLockException, LockdownException {
        osTraceLockdownClient.start(outputStream);
    }

    public void startWithFile(String fileName) throws IOException {
        osTraceLockdownClient.writeToLogFile(fileName);
    }

    public void syslog() throws IOException, LockdownException, DeviceScreenLockException {
        this.osTraceLockdownClient.syslog(null);
    }

    public List getPidList() throws IOException, LockdownException, DeviceScreenLockException {
         return  osTraceLockdownClient.getPidList();
    }



}
