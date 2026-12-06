package com.xiao.ios.tools;

import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.lockdownService.amfi.AmfiLockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class Idevicedevmodectl extends BaseDeviceTool {

    private static final String DOMAIN = "com.apple.security.mac.amfi";
    private static final String KEY = "DeveloperModeStatus";
    private AmfiLockdownClient amfiClient;
    private static final Logger logger = LoggerFactory.getLogger(Idevicedevmodectl.class);

    public Idevicedevmodectl(String deviceUDID) {
        super(deviceUDID);
    }

    private void prepareClient() throws DeviceScreenLockException {
        prepareDevice();
        amfiClient = AmfiLockdownClient.create(device, muxdClient);
        addServiceClient(amfiClient);
    }

    public boolean getStatus() throws IOException, LockdownException {
        try (LockdownValue lv = new LockdownValue(deviceUDID)) {
            NSNumber res = lv.getValue(KEY, DOMAIN);
            logger.info("getStatus res = {}", res.boolValue());
            return res.boolValue();
        }
    }

    public void enable0() throws LockdownException {
        try (Idevicedevmodectl cl = new Idevicedevmodectl(deviceUDID)) {
            cl.prepareClient();
            cl.amfiClient.enable0();
        } catch (LockdownException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Ignore the close enable0 for device = {}", deviceUDID);
        }
    }

    public void enable() throws LockdownException {
        try (Idevicedevmodectl cl = new Idevicedevmodectl(deviceUDID)) {
            cl.prepareClient();
            cl.amfiClient.enable();
        } catch (LockdownException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Ignore the close enable for deice = {}", deviceUDID);
        }
    }

    public void enable2() throws LockdownException {
        try (Idevicedevmodectl cl = new Idevicedevmodectl(deviceUDID)) {
            cl.prepareClient();
            cl.amfiClient.enable2();
        } catch (LockdownException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Ignore the close enable2 for device = {}", deviceUDID);
        }
    }

    public void disable() throws LockdownException {
        try (Idevicedevmodectl cl = new Idevicedevmodectl(deviceUDID)) {
            cl.prepareClient();
            cl.amfiClient.disable();
        } catch (LockdownException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Ignore the close disable for device = {}", deviceUDID);
        }
    }
}
