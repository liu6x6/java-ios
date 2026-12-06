package com.xiao.idb;

import com.xiao.ios.IosDeviceManager;
import com.xiao.idb.utils.MyLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.util.Map;



@CommandLine.Command(name = "devices", description = "List connected iOS devices.")
public class DevicesCommand implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(DevicesCommand.class);

    @Override
    public void run() {
        // Logic to list connected devices
        logger.debug("Listing all connected devices...");
        Map<Integer, String> map = IosDeviceManager.shareInstance().listDevice();
        for (String uuid : map.values()) {
            MyLogger.logWarning(uuid);
        }


    }

}
