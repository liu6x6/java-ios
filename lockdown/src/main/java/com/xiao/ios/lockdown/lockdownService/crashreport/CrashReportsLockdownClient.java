package com.xiao.ios.lockdown.lockdownService.crashreport;

import com.xiao.ios.lockdown.lockdownService.afc.AFCException;
import com.xiao.ios.lockdown.lockdownService.afc.AfcLockdownClient;
import com.xiao.ios.lockdown.lockdownService.afc.message.FileInfo;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class CrashReportsLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(CrashReportsLockdownClient.class);
    private static final String COPY_MOBILE_NAME = "com.apple.crashreportcopymobile";
    private static final String CRASH_MOVER_NAME = "com.apple.crashreportmover";
    private final MuxdDeviceInfos device;

    private LockdownClient client2;

    private AfcLockdownClient afc;

    private CrashReportsLockdownClient(MuxdDeviceInfos device, LockdownClient lockdownClient) {
        super(lockdownClient);
        this.device = device;
    }

    public static CrashReportsLockdownClient create(MuxdDeviceInfos device) {
        return new CrashReportsLockdownClient(device, LockdownClient.connect(device));
    }


    public void prepareCopy() throws DeviceScreenLockException, IOException, LockdownException {
        lockdownClient.startService(COPY_MOBILE_NAME, device.getUDID());
        afc = new AfcLockdownClient(lockdownClient) ;

    }

    public void moveReports() throws DeviceScreenLockException, IOException, LockdownException {
        logger.info("moving crashreports to .");
        client2 = LockdownClient.connect( device);

        client2.startService(CRASH_MOVER_NAME, device.getUDID());
        byte[] ping = new byte[4];
        client2.getLockdownStream().readBytes(ping);
         String string = new String(ping, StandardCharsets.UTF_8);

         if (!string.equalsIgnoreCase("ping")) {
             logger.error("did not receive the ping");
         }

         logger.debug("ping received");
    }

    public void listReports(String cwd) throws IOException {

        logger.debug("start to list files at {}",cwd);
        List<String> files = afc.readDirectory(cwd);
        logger.debug("files are {}",files);
    }

    public String treeReports() throws IOException, AFCException {
        return  afc.tree(".");
    }


    public void copyReports(String cwd, String pattern, String targetDir ) throws IOException, AFCException {
        File target = new File(targetDir);
        if (!target.isDirectory()) {
            logger.error("targetDir = {}  is not a folder",targetDir);
        }
        logger.debug("start to read files at {}",cwd);
        List<String> files = afc.readDirectory(cwd);
        logger.debug("files are {}",files);

        for (String f : files) {
            if (f.equals(".") || f.equals("..")) {
                continue;
            }
            String devicePath = cwd + "/" + f;
            String targetFilePath = targetDir + File.separator + f;

            FileInfo fileInfo = afc.readFileInfo(devicePath);

            if (fileInfo.isDir()) {

                var file = new File(targetFilePath);
                if (file.mkdir()) {
                   logger.info("Directory created successfully!");
                } else {
                    logger.error("Directory already exists or could not be created.");
                }

                copyReports(devicePath,"*",targetFilePath);
                continue;
            }
            // download single file
            try (InputStream in = afc.createDownloadFileStream(devicePath);
                 OutputStream out = new FileOutputStream(targetFilePath)) {
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }
        }
    }


    public void removeReports(String cwd) throws IOException {

        List<String> files = afc.readDirectory(cwd);
        logger.debug("files are {}",files);

        for (String f : files) {
            if (f.equals(".") || f.equals("..")) {
                continue;
            }
            String devicePath = cwd + "/" + f;
            afc.removePath(devicePath);
        }
    }


    public void clear() throws IOException {
        List<String> list = ls("/");
        for (String item : list) {
            afc.removePath(item);
        }
    }

    public List<String> ls(String path) throws IOException {
        return afc.readDirectory(path);
    }

    public void pull(String output, String entry, boolean erase) {
        // afcLockdownClient. read all folder
    }

    public void flush() throws IOException, LockdownException, DeviceScreenLockException {
        try(LockdownClient flushClient = LockdownClient.connect(device)) {
            flushClient.startService(CRASH_MOVER_NAME, device.getUDID());
            flushClient.getLockdownStream().readLockdownResponse();
        }
    }

    public void watch() {
        // TODO
    }

    public void getNewSysdiagnose() {
        // TODO
    }

    @Override
    public void close() throws IOException {
//        if (client2 != null) {
//            client2.close();
//        }

        if(afc !=null) {
            afc.close();
            afc = null;
        }
        super.close();
    }
}
