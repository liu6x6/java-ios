package com.xiao.ios.lockdown.lockdownService.houseArrest;

import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.afc.AfcLockdownClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class HouseArrestLockdownClient extends BaseLockdownClient {
    private static final Logger logger = LoggerFactory.getLogger(HouseArrestLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.mobile.house_arrest";
    public static final String RSD_SERVICE_NAME = "com.apple.mobile.house_arrest.shim.remote";

    public HouseArrestLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    private HouseArrestLockdownClient(LockdownStream lockdownStream) {
        super(lockdownStream);
    }

    public static HouseArrestLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient lockdownClient = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new HouseArrestLockdownClient(lockdownClient);
    }

    public static HouseArrestLockdownClient create(MuxdDeviceInfos device, String host, int port) throws RemoteServiceConnectionException {
        logger.info("Creating RSD lockdown stream to {}", device.getUDID());
        LockdownStream rsdLockdownStream = RSDClient.createRSDLockdownStream(host, port, "HouseArrestLockdownClient");
        return new HouseArrestLockdownClient(rsdLockdownStream);
    }


    public AfcLockdownClient openAppAFC(String bundleId, AFCCommand command) throws IOException, LockdownException, DeviceScreenLockException {
        HouseArrestRequest request = new HouseArrestRequest();
        request.identifier = bundleId;
        request.command = command.name();
        getLockdownStream().writeLockdownMessage(request);
        HouseArrestResponse response = getLockdownStream().readLockdownResponse(HouseArrestResponse.class);
        if (response.status.equals("Complete")) {
            return new AfcLockdownClient(this);
        }
        logger.error("Failed to openAppAFC for APP:{}",bundleId);
        throw new LockdownException("create AFCClient Failed");
    }

    public enum AFCCommand {
        VendContainer,
        VendDocuments
    }
}
