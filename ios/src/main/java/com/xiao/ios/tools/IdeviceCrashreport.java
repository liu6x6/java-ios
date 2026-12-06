package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.afc.AFCException;
import com.xiao.ios.lockdown.lockdownService.crashreport.CrashReportsLockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class IdeviceCrashreport extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(IdeviceCrashreport.class);
    private  CrashReportsLockdownClient  client;


    public IdeviceCrashreport(String deviceUDID) throws IOException, LockdownException {
        super(deviceUDID);

        prepareDevice();
        prepareLockdown();

    }

    public IdeviceCrashreport(RsdDevice rsdDevice) {
        super(rsdDevice);
    }

    public void collectReports(String targetFolder) throws DeviceScreenLockException, IOException, LockdownException, AFCException {
        client = CrashReportsLockdownClient.create(device);
        client.moveReports();
        client.prepareCopy();
        client.copyReports(".","",targetFolder);
    }

    public String treeReports() throws DeviceScreenLockException, IOException, LockdownException, AFCException {
        client = CrashReportsLockdownClient.create(device);
        client.moveReports();
        client.prepareCopy();
        return client.treeReports();

    }

    public static void main(String[] args) throws Exception {
        var id = "00008101-000D58161E03001E";
        var folder = "/Users/xiao/Desktop/111";
        IdeviceCrashreport ideviceCrashreport = new IdeviceCrashreport(id);
        ideviceCrashreport.collectReports(folder);

//        var treeReports = ideviceCrashreport.treeReports();
//        logger.info("\n{}",treeReports);
    }

}
