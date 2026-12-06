package com.xiao.ios.tools;

import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.lockdownService.mdm.MdmLockdownClient;
import com.xiao.ios.lockdown.lockdownService.springBoard.SpringBoardClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.io.File;

public class IdeviceresetITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdeviceresetTest");

    @Test
    public void  test_tool() throws Exception {
        IDummydevicereset idevicereset = new IDummydevicereset("45CF3C28CF5CB9704F71327733D78CE4830CAB43");
        idevicereset.test2();
    }

    public class IDummydevicereset extends Idevicereset {
        public IDummydevicereset(String udid) {
            super(udid);
        }

        public void test2() throws Exception {
            prepareLockdown();
//        lockdownClient.openZoomTouch(true);

            boolean isDark = lockdownClient.isDarkModel();
            logger.info("isDark = {}", isDark);
//        lockdownClient.invertDisplayModule(false);
            boolean isOpen = lockdownClient.isSpeakAutoOpen();
            logger.info("isOpen = {}", isOpen);
            lockdownClient.openSpeakAuto(false);
            boolean monoOpen = lockdownClient.isMonoAudioKeyOpen();
            logger.info("monoOpen = {}", monoOpen);
            lockdownClient.openMonoAudio(true);
//        lockdownClient.openZoomTouch(false);
            NSNumber value1 = lockdownClient.getValue("VoiceOverTouchEnabledByiTunes", "com.apple.Accessibility");
            lockdownClient.setValue(LockdownClient.ACCESSIBILITY_DOMAIN, lockdownClient.MONO_AUDIO_KEY, new NSNumber(true));
        }

        public void test() throws Exception {
            prepareLockdown();
//        MobileConfigClient configClient = MobileConfigClient.create(c,device);
//        LockdownClient3 lockdownClient3 = LockdownClient3.connect(c, device);
//        bypassSetup(c);
///*
            MdmLockdownClient mdmClient = MdmLockdownClient.create(device);
            // this step is for clouldConfiguration
            setCloudConfiguration(mdmClient);
            eraseDevice();
//        bypassSetup(c);
//        bypassSetup1(c);
//*/

            try {

                // all of these data could get before start session
//            Version value0 = lockdownClient3.getProductVersion();
//            String value01 = lockdownClient3.getProductName();
//            String value02 = lockdownClient3.getProductType();
//            String value03 = lockdownClient3.getBuildVersion();
//            String value04 = lockdownClient3.getDeviceName();
//            String value05 = lockdownClient3.getDeviceClass();
//            lockdownClient3.getIconState();
//            lockdownClient3.startSession();
                //Prohibite get after start session
//           NSNumber value1 = lockdownClient3.getValue1("SetupDone","com.apple.purplebuddy");
                //Activated  Unactivated
//            NSString value2 = lockdownClient3.getValue1("ActivationState",null);
//            NSString value1 = lockdownClient3.getValue1("RestoreState","com.apple.purplebuddy");
//            NSNumber value1 = lockdownClient3.getValue1("AssistantPresented","com.apple.purplebuddy");
//            NSString SetupStateValue = lockdownClient3.getValue1("SetupState","com.apple.purplebuddy");
//            logger.info("SetupStateValue = " + SetupStateValue);

                // just a empty dict?
//            NSDictionary value1 = lockdownClient3.getValue1(null,"com.apple.purplebuddy");
//            NSString value1 = lockdownClient3.getValue1("SetupState","com.apple.purplebuddy");
//            lockdownClient3.setValue("com.apple.purplebuddy","SetupVersion",new NSNumber(12));
//            Thread.sleep(300);
//            NSNumber setupDoneValue = lockdownClient3.getValue1("SetupDone", "com.apple.purplebuddy");
//            NSNumber value1 = lockdownClient3.getValue1("SetupVersion", "com.apple.purplebuddy");
//            NSNumber value1 = lockdownClient3.getValue1("VoiceOverTouchEnabledByiTunes", "com.apple.Accessibility");
////            NSNumber value1 = lockdownClient3.getValue1("SetupVersion", "com.apple.purplebuddy");

//            NSNumber value1 = lockdow//            lockdownClient3.setValue("com.apple.Accessibility","VoiceOverTouchEnabledByiTunes",new NSNumber(0));nClient3.getValue1("EnableWifiConnections", "com.apple.mobile.wireless_lockdown");
////            NSNumber value1 = lockdownClient3.getValue1("SetupVersion", "com.apple.purplebuddy");
//            lockdownClient3.setValue("com.apple.mobile.wireless_lockdown","EnableWifiConnections",new NSNumber(1));

//            logger.info("value1 = " + value1);
//            logger.info("setupDoneValue = " + setupDoneValue);
            } catch (Exception e) {
                logger.info("failed to send Hello :" + e);
            }
        }

        public void testSpringBoard() {
            prepareDevice();
//        MobileConfigClient configClient = MobileConfigClient.create(c,device);
            SpringBoardClient springBoardClient = SpringBoardClient.create(MuxdDeviceClientFactory.create(), device);
            String bundleId = "com.microfocus.flutterUicatalog";
            try {
                springBoardClient.getOrientation();
                byte[] imageData = springBoardClient.getAppIcon(bundleId);
                File homeDir = FileUtils.getUserDirectory();
                String p1 = homeDir.getAbsolutePath() + File.separator + "Desktop" + File.separator + "testIcon.png";
                FileUtils.writeByteArrayToFile(new File(p1), imageData);

                byte[] imageData2 = springBoardClient.getWallpaper();
//            File homeDir = FileUtils.getUserDirectory();
                String p2 = homeDir.getAbsolutePath() + File.separator + "Desktop" + File.separator + "testWall.png";
                FileUtils.writeByteArrayToFile(new File(p2), imageData2);
//            SpringBoardClient2 client2 = lockdownServiceEntryClient.startLockdownService(SpringBoardClient2.class);
//            client2.getOrientation();
            } catch (Exception e) {
                logger.info("Failed to send Hello");
            }
        }
    }
}
