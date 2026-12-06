package com.xiao.idb;

import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.lockdown.lockdownService.installation.AppInfo;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.tools.AppLauncher;
import com.xiao.ios.tools.Ideviceinstaller;
import com.xiao.idb.utils.MyLogger;
import com.xiao.idb.utils.XPCHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.IOException;
import java.util.List;


@CommandLine.Command(name = "app",
        description = "list Apps, install app, uninstall app, kill app, get pid")
public class AppCommand extends BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(AppCommand.class);


    @CommandLine.Option(
            names = {"-l", "--list"},
            description = "List all installed apps.")
    private boolean listApps;


    @CommandLine.Option(
            names = {"-i", "--install"},
            description = "Install an APK on the device.",
            paramLabel = "IPA_PATH")
    private String ipaPath;

    @CommandLine.Option(
            names = {"-U", "--uninstall"},
            description = "Uninstall an app by bundle ID.",
            paramLabel = "BUNDLE_ID")
    private String bundleId;

    @CommandLine.Option(
            names = {"-L","--launch"},
            description = "Launch an app by bundle ID.",
            paramLabel = "BUNDLE_ID"
    )
    private String launchId;

    @CommandLine.Option(
            names = {"-k","--kill"},
            description = "Kill an app by bundle ID. or by pid",
            paramLabel = "BUNDLE_ID"
    )
    private String killId;

    @CommandLine.Option(
            names = {"-g","--getpid"},
            description = "Get an app's pid by bundle ID.",
            paramLabel = "BUNDLE_ID"
    )
    private String getpid;


    @CommandLine.Option(
            names = {"-f","--full"},
            description = "list all details"
    )
    private boolean fullDetail;


    @Override
    public void run() {
        super.run();
         MyLogger.logInfo("running app command device: " + deviceId);
        if (listApps) {
            listApps();
        }
        else if (bundleId != null) {
            removeApp(bundleId);
        }
        else if (launchId != null) {
            launchApp(launchId);
        } else if (killId != null) {
            killApp(killId);

        } else if (ipaPath != null) {
            installAPP(ipaPath);
        } else if (getpid != null) {
            getPid();
        } else {
            MyLogger.logError("Could not parse the command");
        }

    }

    private void killApp(String bundleId) {
        try {
            if (XPCHelper.isVersionGreatThan17(deviceId)) { // need use the xpc way to do it
                XPCHelper.prepareXPC(deviceId);
            }

            try {
              int pid = Integer.parseInt(bundleId);
                try (AppLauncher appLauncher = new AppLauncher(deviceId)) {
                    appLauncher.killApp(pid);
                }
                return;
            } catch (NumberFormatException e) {
                logger.warn("not integer, will try to kill by bundleId");
            }

            MyLogger.logWarning("Will kill app :" + killId);
            IosDeviceManager.shareInstance().killApp(deviceId,killId);
        } catch (IOException | RuntimeException | InstrumentsException | DeviceScreenLockException e) {
            logger.error("failed to kill app {}",bundleId,e);
        }
    }

    private void launchApp(String bundleId) {
        try {
            if (XPCHelper.isVersionGreatThan17(deviceId)) { // need use the xpc way to do it
                XPCHelper.prepareXPC(deviceId);
            }

            IosDeviceManager.shareInstance().launchApp(deviceId,bundleId);
        } catch (Exception e) {
            logger.error("Failed to launch app {}",bundleId,e);
        }
    }

    private void listApps()  {
        try {
            List<AppInfo> appInfoList = IosDeviceManager.shareInstance().getInstalledApp(deviceId);

            // use simple way to list
            MyLogger.logInfo("=====================================================");
            for (AppInfo appInfo: appInfoList) {
                if (!fullDetail){
                    MyLogger.logInfo(appInfo.bundleId + " " + "\"" + appInfo.bundleVersion + "\" \"" + appInfo.displayName + "\"" );

                } else {
                    MyLogger.logInfo(appInfo.bundleId + " " + "\"" + appInfo.bundleVersion + "\" \""
                            + appInfo.displayName + "\" \"" + appInfo.path + "\"");

                }
            }
            // or print it as json
//            Gson gson = new GsonBuilder().setPrettyPrinting().create();
//            // Convert list to pretty JSON
//            String prettyJson = gson.toJson(appInfoList);
//            MyLogger.logJson(prettyJson);
        } catch (IOException e) {
            logger.error("{} [iOS] Failed to get app list", deviceId, e);
        }

    }

    private void removeApp(String bundleId)  {
        try {
            IosDeviceManager.shareInstance().uninstallApp(deviceId,bundleId);
        } catch (IOException e) {
            logger.error(" [iOS] Failed to remove app {}", bundleId, e);

        }
    }

    private void installAPP(String ipaPath) {

        try (Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceId)) {
            ideviceinstaller.setAdditionaLogger(logger);
             ideviceinstaller.installApp(ipaPath);
        } catch (Exception e) {
            logger.error("{} [iOS] Failed to install app {}", deviceId,ipaPath, e);
         }

    }

    private void getPid() {
        try {
            if (XPCHelper.isVersionGreatThan17(deviceId)) {
                XPCHelper.prepareXPC(deviceId);
            }
            int pid = IosDeviceManager.shareInstance().getPid(deviceId,getpid);
            MyLogger.logInfo("" + pid);
        } catch ( DeviceScreenLockException e) {
            logger.error("{} [iOS] Failed to get pid for app.", getpid, e);

        }
    }
}