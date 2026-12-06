package com.xiao.idb;

import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.idb.utils.MyLogger;
import picocli.CommandLine;

@CommandLine.Command(name = "reboot", description = "Reboot a connected device.")
public class RebootCommand extends BaseCommand {

    @CommandLine.Option(
            names = {"-t", "--timeout"},
            description = "Timeout in seconds.")
    private Integer timeout = 30; // Default tim

    @Override
    public void run() {
       super.run();
       MyLogger.logWarning("Rebooting device with ID: " + deviceId);
        try {
            IosDeviceManager.shareInstance().restartDevice(deviceId);
        } catch (DeviceScreenLockException e) {
            throw new RuntimeException(e);
        }

    }
}
