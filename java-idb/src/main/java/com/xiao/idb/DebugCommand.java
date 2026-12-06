package com.xiao.idb;

import com.xiao.idb.utils.MyLogger;
import com.xiao.idb.utils.XPCHelper;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.lockdownService.debug.DebugServerException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.tools.DeviceDebug;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.IOException;


@CommandLine.Command(name = "debug",
        description = "use lldb debug to launch App, use this way to launch flutter APP")
public class DebugCommand extends BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(DebugCommand.class);

    @CommandLine.Option(
            names = {"-r","--run"},
            description = "debug way to run an app by bundle ID.",
            paramLabel = "BUNDLE_ID"
    )
    private String launchId;


    @CommandLine.Option(
            names = {"-s", "--start"},
            description = "just for start debug server")
    private boolean startDebugServer;


    @Override
    public void run() {
        super.run();
        MyLogger.logInfo("running debug command device: " + deviceId);
        startDebugServer();

        if (startDebugServer) {
            logger.info("start debug server");

        } else if (launchId != null) {
            debugRun();
        }

    }

    private void startDebugServer() {

        RsdDevice rsdDevice = XPCHelper.prepareXPC(deviceId);

        try ( DeviceDebug deviceDebug = new DeviceDebug(rsdDevice)) {
            deviceDebug.startDebugServer();
        } catch (DeviceScreenLockException | IOException e) {
            logger.error("could not start debug server ", e);
        }

    }

    private void debugRun()  {

        if (XPCHelper.isVersionGreatThan17(deviceId)) {
            RsdDevice rsdDevice = XPCHelper.prepareXPC(deviceId);
            try (DeviceDebug deviceDebug = new DeviceDebug(rsdDevice)) {
                deviceDebug.run17(launchId);
            } catch (DebugServerException | IOException | LockdownException | DeviceScreenLockException e) {
                logger.error("could not start deviceDebug", e);
            }
        } else {
            try (DeviceDebug deviceDebug = new DeviceDebug(deviceId)) {
            deviceDebug.run(launchId);
            } catch (Exception e) {
                logger.error("could not start deviceDebug", e);
            }
         }
    }


}