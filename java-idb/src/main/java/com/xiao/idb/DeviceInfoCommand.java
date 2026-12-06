package com.xiao.idb;

import com.dd.plist.NSObject;
import com.xiao.ios.tools.Ideviceinfo;
import com.xiao.ios.util.PlistUtils;
import com.xiao.idb.utils.MyLogger;
import picocli.CommandLine;

import java.io.IOException;
import java.util.HashMap;



@CommandLine.Command(name = "deviceinfo", description = "get device info")
public class DeviceInfoCommand extends BaseCommand {


    @CommandLine.Option(
            names = {"-s", "--simple"},
            description = "only simple info")
    private boolean isSimple = false;

//    TBD
    @CommandLine.Option(
            names = {"-k", "--key"},
            description = "only query key specified by NAME. Default: All keys.")
    private String key = "";

    @Override
    public void run() {
        super.run();
        try (Ideviceinfo ideviceinfo = new Ideviceinfo(deviceId)){
            HashMap<String, NSObject> result;
            if (isSimple) {
                result = ideviceinfo.getSimpleDeviceInfo().getHashMap();
            } else {
                result = ideviceinfo.getDeviceInfo().getHashMap();
            }

            for (var entry : result.entrySet()) {
                var k = entry.getKey();
                var value = entry.getValue();
                MyLogger.logInfo(k + " : " + PlistUtils.toDisplayString(value));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }


    }
}