package com.xiao.idb;

import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.tools.PortForwardUnit;
import com.xiao.idb.utils.MyLogger;
import picocli.CommandLine;

// TBD
// --list  list all portForward
// --remove

@CommandLine.Command(
        name = "forward",
        description = "Forwards TCP traffic from iOS device to localhost port"
)
public class PortForward extends BaseCommand {

    @CommandLine.Parameters(
    index = "0",
    description = "The port on PC side.",
    arity = "1")
    private int port1;

    @CommandLine.Parameters(
            index = "1",
            description = "The port on iOS side.",
            arity = "1"
    )
    private int port2;


    @Override
    public void run() {
        super.run();
        MyLogger.logInfo("will do port forward for " + port2 + " to " + port1);
        startForward();

    }

    public void startForward() {
        PortForwardUnit unit = IosDeviceManager.shareInstance().startPortForward(deviceId, port1, port2);
        try {
            unit.getThreadHandler().join();
        } catch (InterruptedException e) {
            MyLogger.logError("Will stop port: " + port2 + " forward for device: " + deviceId);
        }

    }
}
