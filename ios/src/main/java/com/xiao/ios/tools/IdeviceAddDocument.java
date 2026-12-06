package com.xiao.ios.tools;

import com.xiao.ios.lockdown.lockdownService.afc.AFCException;
import com.xiao.ios.lockdown.lockdownService.afc.AfcLockdownClient;
import com.xiao.ios.lockdown.lockdownService.afc.message.FileInfo;
import com.xiao.ios.lockdown.lockdownService.houseArrest.HouseArrestLockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Paths;
import java.util.List;

public class IdeviceAddDocument extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(IdeviceAddDocument.class);

    private HouseArrestLockdownClient houseArrestClient;
    private AfcLockdownClient afcClient;
    private final String bundleId;

    public IdeviceAddDocument(String deviceUDID, String bundleId) {
        super(deviceUDID);
        this.bundleId = bundleId;
    }

    public void pushFileToDocument(String filePath) throws IOException, LockdownException, DeviceScreenLockException {
        File file = new File(filePath);

        String name = file.getName();
        String devicePath = "/Documents/" + name;

        pushFile(filePath,devicePath);
    }

    public void pushFile(String filePath,String devicePath) throws IOException, LockdownException, DeviceScreenLockException {

        logger.info("push file {} to {} for app {} ", filePath, devicePath,bundleId);

        File file = new File(filePath);
        if (!file.exists()) {
            logger.error("File {} is not exist", filePath);
            return;
        }
        prepareAFC();

        try (InputStream is = new FileInputStream(file);
             OutputStream os = afcClient.createUploadFileStream(devicePath)) {
            IOUtils.copyLarge(is, os, new byte[1024 * 1024]);
        }
    }

    public String tree() throws DeviceScreenLockException, IOException, LockdownException, AFCException {
        prepareAFC();
        logger.info("Going to list files from document for app {} ", bundleId);

        String devicePath = "/Documents";
        return afcClient.tree(devicePath);
    }

    public String tree(String devicePath) throws DeviceScreenLockException, IOException, LockdownException, AFCException {
        prepareAFC();
        logger.info("Going to tree files at {}  for app {} ", devicePath,bundleId);
        return afcClient.tree(devicePath);
    }

    public void rename(String from,String to) throws DeviceScreenLockException, IOException, LockdownException {
        prepareAFC();

        afcClient.renamePath(from,to);
    }

    public void remove(String name) throws DeviceScreenLockException, IOException, LockdownException {
        prepareAFC();
        afcClient.removePath(name);
    }

    public void mkdir(String dirName) throws DeviceScreenLockException, IOException, LockdownException {
        prepareAFC();
        afcClient.makeDirectory(dirName);
    }

    public FileInfo info(String name) throws DeviceScreenLockException, IOException, LockdownException, AFCException {
        prepareAFC();
        return afcClient.readFileInfo(name);
    }

    public List<String> list(String devicePath) throws DeviceScreenLockException, IOException, LockdownException {
        prepareAFC();
        logger.info("Going to list files at {} for app {} ", devicePath,bundleId);

        return afcClient.readDirectory(devicePath);
    }

//    public String list(String devicePath) throws DeviceScreenLockException, IOException, LockdownException {
//        logger.info("Going to list files at {}} for app {} ", devicePath,bundleId);
//        String result = "";
//        prepareAFC();
//        List<String> list = afcClient.readDirectory(devicePath);
//
//        for (String s : list) {
//            if (s.equalsIgnoreCase(".") || s.equalsIgnoreCase("..")) {
//                continue;
//            }
//            result +=  s + "\n";
//        }
//
//        return result;
//    }


    public List<String> listDocument() throws DeviceScreenLockException, IOException, LockdownException {
        prepareAFC();
        logger.info("Going to list files from document for app {} ", bundleId);

        String devicePath = "/Documents" ;
        return afcClient.readDirectory(devicePath);
    }

    public void copyFiles(String cwd,  String targetDir) throws IOException, DeviceScreenLockException, LockdownException, AFCException {
        prepareAFC();
        File target = new File(targetDir);
        if (!target.isDirectory()) {
            logger.error("targetDir = {}  is not a folder",targetDir);
        }
        logger.debug("start to read files at {}",cwd);

        List<String> files = afcClient.readDirectory(cwd);
        logger.debug("files are {}",files);

        for (String f : files) {
            if (f.equals(".") || f.equals("..")) {
                continue;
            }
            String devicePath = cwd + "/" + f;
            String targetFilePath = targetDir + File.separator + f;

            FileInfo fileInfo = afcClient.readFileInfo(devicePath);

            if (fileInfo.isDir()) {

                var file = new File(targetFilePath);
                if (file.mkdir()) {
                    logger.info("Directory created successfully!");
                } else {
                    logger.error("Directory already exists or could not be created.");
                }

                copyFiles(devicePath,targetFilePath);
                continue;
            }
            // download single file
            try (InputStream in = afcClient.createDownloadFileStream(devicePath);
                 OutputStream out = new FileOutputStream(targetFilePath)) {
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }
        }
    }

    public void pullFileFromDocument(String fileName, String targetPath) throws IOException, LockdownException, DeviceScreenLockException {
        logger.info("Going to pull file {} from document for app {} ", fileName, bundleId);
        String devicePath = "/Documents/" + fileName;
         pullFile(devicePath,targetPath);
    }

    public byte[] pullFileFromDocument(String fileName) throws IOException, LockdownException, DeviceScreenLockException {

        logger.info("Going to pull file {} from document for app {} ", fileName, bundleId);

        String devicePath = "/Documents/" + fileName;
         return pullFile(devicePath);
    }

    public void pullFile(String fileName, String targetPath) throws IOException, LockdownException, DeviceScreenLockException {

        File file = new File(targetPath);
        var target = targetPath;
        if (file.isDirectory()) {
            target = targetPath + File.separator +  Paths.get(fileName).getFileName().toString();
        }

        logger.debug("Going to pull file {} from  app {} ", fileName, bundleId);

        prepareAFC();
        InputStream inputStream = afcClient.createDownloadFileStream(fileName);

        byte[] bytes = IOUtils.toByteArray(inputStream);
        if (bytes.length == 0) {
            logger.error("We could not read the file {} from app {} in device {}", fileName, bundleId, deviceUDID);
        }
        FileUtils.writeByteArrayToFile(new File(target),bytes);
    }

    public byte[] pullFile(String fileName) throws IOException, LockdownException, DeviceScreenLockException {
        prepareAFC();

        logger.debug("Going to pull file {} from  app {} ", fileName, bundleId);

        InputStream inputStream = afcClient.createDownloadFileStream(fileName);

        byte[] bytes = IOUtils.toByteArray(inputStream);
        if (bytes.length == 0) {
            logger.error("We could not read the file {} from app {} in device {}", fileName, bundleId, deviceUDID);
        }
        return bytes;
    }


    private void prepareAFC() throws IOException, LockdownException, DeviceScreenLockException {
        if(afcClient == null) {
            prepareDevice();
            prepareHouseArrest();

            if (houseArrestClient != null) {
                logger.debug("we have the budlieId ?");
                afcClient = houseArrestClient.openAppAFC(bundleId, HouseArrestLockdownClient.AFCCommand.VendContainer);
            } else {
                prepareDevice();
//                prepareLockdown();
                afcClient = AfcLockdownClient.create(device, muxdClient);
            }
        }
    }

    private void prepareHouseArrest() throws IOException, DeviceScreenLockException, LockdownException {
        if (bundleId == null) {
            logger.error("no need start houseArrestClient");
            return;
        }

        RsdDevice rsdDevice = Entrance.getDeviceManager().get(deviceUDID);
        if (rsdDevice != null) {
            if (rsdDevice.trustedRsd == null) {
                rsdDevice.connectTrustedRsd();
            }
            var host = rsdDevice.trustedRsd.address;
            var port = rsdDevice.trustedRsd.getServicePort(HouseArrestLockdownClient.RSD_SERVICE_NAME);
            houseArrestClient = HouseArrestLockdownClient.create(device, host, port);
            houseArrestClient.sendRSDCheckin();
        } else {
            houseArrestClient = HouseArrestLockdownClient.create(device, muxdClient);
        }
    }
}
