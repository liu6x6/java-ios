package com.xiao.ios.tools;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.mdm.CloudConfiguration;
import com.xiao.ios.lockdown.lockdownService.mdm.MdmLockdownClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;

public class Idevicereset extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(Idevicereset.class);
    private static final String DOMAIN = "com.apple.PurpleBuddy";
    private static final String DOMAIN2 = "com.apple.purplebuddy";
    private static final String DOMAIN_INTERNATIONAL = "com.apple.international";
    private static final String LOCALE = "Locale";

    public Idevicereset(String deviceUDID) {
        super(deviceUDID);
    }

    public void eraseDevice() {
        try (MdmLockdownClient client = MdmLockdownClient.create(device)) {
            client.sendHello();
            client.eraseDevice();
            client.disconnect();
        } catch (Exception e) {
            logger.error("Failed to eraseDevice.", e);
        }
    }

    public void activeDevice() throws LockdownException, IOException {
        MuxdClient muxdClient = MuxdDeviceClientFactory.create();
        LockdownClient lockdownClient = LockdownClient.connect(muxdClient, device);
        lockdownClient.startSession();
        NSString value2 = lockdownClient.getValue("ActivationState", null);
        if ("Unactivated".equalsIgnoreCase(value2.toString())) {
            ProcessBuilder processBuilder = new ProcessBuilder();
            processBuilder.command(Arrays.asList("ideviceactivation", "activate", "activate", device.getUDID()));
            processBuilder.start();
        } else {
            logger.info("device is been activated.");
        }
    }

    public void bypassSetup() throws LockdownException {
        MuxdClient muxdClient = MuxdDeviceClientFactory.create();
        LockdownClient lockdownClient3 = LockdownClient.connect(muxdClient, device);

        try {
            lockdownClient3.startSession();
            // setValue
            lockdownClient3.setValue(DOMAIN, "SetupDone", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN, "SetupState", "SetupUsingAssistant");
            lockdownClient3.setValue(DOMAIN, "AssistantPresented", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN, "SetupVersion", new NSNumber(11));
            lockdownClient3.setValue(DOMAIN, "setupMigratorVersion", new NSNumber(7));
            lockdownClient3.setValue(DOMAIN, "PhoneNumberPermissionPresentedKey", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN, "HSA2UpgradeMiniBuddy3Ran", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN, "LockdownSetLagnuage", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN, "LockdownSetLocale", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN, "SetupFinishedAllSteps", new NSNumber(1));
            lockdownClient3.setValue(null, "TimeZone", "Asia/Shanghai");
            lockdownClient3.setValue(null, "Uses24HourClock", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN_INTERNATIONAL, "Language", "zh-Hans");
            lockdownClient3.setValue(DOMAIN_INTERNATIONAL, LOCALE, "zh_CN");
            lockdownClient3.setValue(DOMAIN, "ForceNoBuddy", new NSNumber(1));
        } catch (Exception e) {
            logger.error("Failed to bypass setup.", e);
        }
    }

    public void bypassSetup1() throws LockdownException {
        MuxdClient muxdClient = MuxdDeviceClientFactory.create();
        LockdownClient lockdownClient3 = LockdownClient.connect(muxdClient, device);
        try {
            lockdownClient3.startSession();
            lockdownClient3.startHandshake();
            // China only
            lockdownClient3.setValue(null, "TimeZone", "Asia/Shanghai");
            lockdownClient3.setValue(null, "Uses24HourClock", new NSNumber(1));
            lockdownClient3.setValue(DOMAIN_INTERNATIONAL, LOCALE, "zh_CN");
            lockdownClient3.setValue(DOMAIN_INTERNATIONAL, "Language", "zh-Hans");

            lockdownClient3.setValue(DOMAIN2, "SetupDone", 1);
            lockdownClient3.setValue(DOMAIN2, "SetupFinishedAllSteps", 1);
            lockdownClient3.setValue(DOMAIN2, "ForceNoBuddy", 1);
            lockdownClient3.setValue(DOMAIN2, "SetupVersion", 11);
        } catch (Exception e) {
            logger.error("Failed to bypass setup.", e);
        }
    }

    public void waitForSetupWizard() throws LockdownException {
        MuxdClient muxdClient = MuxdDeviceClientFactory.create();
        LockdownClient lockdownClient3 = LockdownClient.connect(muxdClient, device);
        try {
            while (true) {
                NSDictionary dictionary = lockdownClient3.getValue(null, DOMAIN);
                if (dictionary.containsKey("setupMigratorVersion") && dictionary.containsKey(LOCALE)) {
                    break;
                } else {
                    Thread.sleep(1000);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void setCloudConfiguration(MdmLockdownClient mdmLockdownClient) {
        try {
            mdmLockdownClient.sendHello();
            CloudConfiguration cloudConfiguration = new CloudConfiguration();
            cloudConfiguration.IsMDMUnremovable = true;
            cloudConfiguration.IsMandatory = true;
            cloudConfiguration.SkipSetup = Arrays.asList(
                    "Location",
                    "Restore",
                    "Android",
                    "AppleID",
                    "TOS",
                    "Siri",
                    "Diagnostics",
                    "Passcode",
                    "Biometric",
                    "Payment",
                    "Zoom",
                    "DisplayTone",
                    "MessagingActivationUsingPhoneNumber",
                    "HomeButtonSensitivity",
                    "CloudStorage",
                    "ScreenSaver",
                    "TapToSetup",
                    "Keyboard",
                    "WatchMigration",
                    "OnBoarding",
                    "TVProviderSignIn",
                    "TVHomeScreenSync");
            cloudConfiguration.AllowPairing = true;
            mdmLockdownClient.setCloudConfiguration(cloudConfiguration);
        } catch (Exception e) {
            logger.info("Failed to setCloudConfiguration.", e);
        }
    }
}
