package com.xiao.idb;

import com.xiao.idb.utils.MyLogger;
import com.xiao.ios.IosDeviceManager;
import picocli.CommandLine;

import java.util.Map;

public abstract class BaseCommand implements Runnable {
    @CommandLine.Option(
            names = {"-u", "--uuid"},
            description = "deviceID",
            required = false
    )
    protected String deviceId;

    @CommandLine.Option(
            names = {"--RSD","useRSD"},
            description = "Use RSD",
            required = false
    )
    protected boolean useRSD;

    @Override
    public void run() {
        if (deviceId == null || deviceId.isEmpty()) {
            MyLogger.logInfo("not set a device, will using the first device");
            findDevice();
        }

    }


    private void findDevice() {
        Map<Integer, String> list = IosDeviceManager.shareInstance().listDevice();
        var v = list.values();
       if (!v.isEmpty()) {

           this.deviceId = v.iterator().next();
           MyLogger.logInfo("ideviceId = " + this.deviceId);

       } else {
           MyLogger.logError("Could not find a iOS devices");
       }
    }

}