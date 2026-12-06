package com.xiao.ios.lockdown.lockdownService.base;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;
import com.dd.plist.NSString;
import com.xiao.ios.rsd.RSDCheckin.RSDCheckinRequest;
import com.xiao.ios.rsd.RSDCheckin.RSDCheckinResponse;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;


// Better way is get the lockdownClient
public abstract class BaseLockdownClient implements Closeable {

    protected LockdownClient lockdownClient;
    protected LockdownStream lockdownStream;

    protected Logger additionaLogger;


    private static final Logger logger = LoggerFactory.getLogger(BaseLockdownClient.class);

    protected BaseLockdownClient(BaseLockdownClient same) {
        this.lockdownClient = same.lockdownClient;
        this.lockdownStream = same.lockdownStream;
    }

    protected BaseLockdownClient(LockdownClient lockdownClient) {
        this.lockdownClient = lockdownClient;
        this.lockdownStream = lockdownClient.getLockdownStream();
    }

    protected BaseLockdownClient(LockdownStream lockdownStream) {
        this.lockdownClient = null;
        this.lockdownStream = lockdownStream;
    }

    public void setAdditionaLogger(Logger additionaLogger) {
        this.additionaLogger = additionaLogger;
    }

    protected void restartLockdown(MuxdDeviceInfos device, String serviceName) throws IOException, LockdownException, DeviceScreenLockException {
        close();
        lockdownClient = LockdownClient.connect(MuxdDeviceClientFactory.create(device.getUDID(), "BaseLockdownClient-" + serviceName), device);
        lockdownClient.startSession();
        lockdownClient.startService(serviceName, device.getUDID());
        lockdownStream = lockdownClient.getLockdownStream();
    }

    public void sendRSDCheckin() throws IOException, LockdownException, DeviceScreenLockException {
        RSDCheckinRequest checkinRequest = new RSDCheckinRequest();
        getLockdownStream().writeLockdownMessage(checkinRequest);
        RSDCheckinResponse response1 = getLockdownStream().readLockdownResponse(RSDCheckinResponse.class);
        if (!response1.getRequestName().equals(RSDCheckinResponse.REQUEST1)) {
            throw new LockdownException("send RSDCheckin failed");
        }
        RSDCheckinResponse response2 = getLockdownStream().readLockdownResponse(RSDCheckinResponse.class);
        if (!response2.getRequestName().equals(RSDCheckinResponse.REQUEST2)) {
            throw new LockdownException("send RSDCheckin failed");
        }
    }

    protected LockdownStream getLockdownStream() {
        return lockdownStream;
    }

    public boolean isResponseGood(NSObject response) {
        if (response instanceof NSDictionary) {
            NSNumber status = (NSNumber) (((NSDictionary) response).get("Status"));
            return status != null && status.intValue() == 0;
        }
        return false;
    }

    public boolean isResponseComplete(NSObject response) {
        if (response instanceof NSDictionary) {
            NSObject complete = (((NSDictionary) response).get("Status"));
            if (complete instanceof NSString && complete.toString().equalsIgnoreCase("Complete")) {
                return true;
            }
        }
        return false;
    }

    protected boolean isOverThan(Version v1) {
        Version v2 = getVersion();
        return v2.compareTo(v1) >= 0;
    }

    protected boolean isLessThan(Version v1) {
        Version v2 = getVersion();
        return v1.compareTo(v2) > 0;
    }

    protected Version getVersion() {
        if(lockdownClient!=null) {
            try {
                return lockdownClient.getProductVersion();
            } catch (Exception e) {
                logger.error("Could not get device Version");
            }
        }
        return null;
    }

    protected <T> T getValue(String key, String domain) throws LockdownException {
        if(lockdownClient!=null) {
            return lockdownClient.getValue(key, domain);
        }

        return null;
    }

    @Override
    public void close() throws IOException {
        if (lockdownClient != null) {
            lockdownClient.close();
            lockdownClient = null;
            lockdownStream = null;
        } else if (lockdownStream != null) {
            lockdownStream.close();
            lockdownStream=null;
        }
    }


    public static boolean isIosBiggerThan14(MuxdDeviceInfos device) {

        try (LockdownClient lockdownClient = LockdownClient.connect(MuxdDeviceClientFactory.create(device.getUDID(), "MuxdDeviceInfos"), device)) {
            Version iOSVersion = lockdownClient.getProductVersion();
            if (iOSVersion.getMajor() >= 14) {
                return true;
            }
        } catch (LockdownException | IOException e) {
            logger.debug("isIosBiggerThan14", e);
        }
        return false;
    }
}
