package com.xiao.idb;


import com.xiao.idb.utils.MyLogger;
import com.xiao.idb.utils.XPCHelper;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.tools.Idevicescreenshot;
import com.xiao.ios.tools.IdevicescreenshotXPC;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

@CommandLine.Command(
        name = "screenshot",
        description = "Take a screenshot of the device. and an optional file name"
)
public class ScreenshotCommand extends BaseCommand {
    private static final Logger logger = LoggerFactory.getLogger(ScreenshotCommand.class);

    @CommandLine.Spec
    private CommandLine.Model.CommandSpec commandSpec;

    @CommandLine.Parameters(
            paramLabel = "FILE_NAME",
            description = "Optional file name to save the screenshot.",
            arity = "0..1"
    )
    private String fileName;

    @Override
    public void run() {
        super.run();
        MyLogger.logInfo("Taking screenshot from device: " + deviceId);
        String outputFileName = fileName != null ? fileName : Paths.get("").toAbsolutePath() + File.separator + generateTimestampedFileName();
        File outputFile = new File(outputFileName);

        try {
            takeScreenshot(deviceId, outputFile);
            logger.info("Screenshot saved to: {}", outputFile.getAbsolutePath());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CommandLine.ExecutionException(commandSpec.commandLine(), "Screenshot interrupted", e);
        } catch (IOException | LockdownException | DeviceScreenLockException | InstrumentsException e) {
            throw new CommandLine.ExecutionException(commandSpec.commandLine(), "Failed to take screenshot: " + e.getMessage(), e);
        }
    }

    private String generateTimestampedFileName() {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        return "screenshot_" + timestamp + ".png";
    }


    private void takeScreenshot(String deviceId, File outputFile) throws IOException, LockdownException, DeviceScreenLockException, InterruptedException, InstrumentsException {

        byte[] imageData = new byte[0];
        if (XPCHelper.isVersionGreatThan17(deviceId)) {
            XPCHelper.prepareXPC(deviceId);
            try(IdevicescreenshotXPC idevicescreenshotXPC = new IdevicescreenshotXPC(deviceId)) {
                imageData = idevicescreenshotXPC.takeScreenshot();
            }

        } else {
            try(Idevicescreenshot idevicescreenshot = new Idevicescreenshot(deviceId)) {
                imageData = idevicescreenshot.takeScreenshot();
            }
        }
        if (imageData.length == 0) {
            throw new IOException("Screenshot returned no image data");
        }
        FileUtils.writeByteArrayToFile(outputFile, imageData);

    }
}