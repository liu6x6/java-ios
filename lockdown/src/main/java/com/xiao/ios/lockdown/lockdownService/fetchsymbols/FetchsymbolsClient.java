package com.xiao.ios.lockdown.lockdownService.fetchsymbols;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;

public class FetchsymbolsClient extends BaseLockdownClient {
    private static final String SERVICE_NAME = "com.apple.dt.fetchsymbols";
    private static final int MAX_CHUNK = 1024 * 1024 * 10;  // 10MB

    private static final Logger logger = LoggerFactory.getLogger(FetchsymbolsClient.class);
    private static final int GET_FILE_LIST_CMD = 0x30303030;
    private MuxdDeviceInfos device;

    private FetchsymbolsClient(LockdownClient client) {
        super(client);
    }

    public static FetchsymbolsClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        FetchsymbolsClient c = new FetchsymbolsClient(client);
        c.device = device;
        return c;
    }

    public String getSymboleFolderName() throws LockdownException, IOException {
        try (LockdownClient lockdownClient = LockdownClient.connect(MuxdDeviceClientFactory.create(device.getUDID(), "FetchsymbolsClient"), device)) {
            lockdownClient.startSession();
            String architecture = lockdownClient.getCPUArchitecture();
            boolean isArm64e = architecture.equalsIgnoreCase("arm64e");
            String buildVersion = lockdownClient.getBuildVersion();
            String productVersion = lockdownClient.productVersion();

            String res = productVersion + " " + "(" + buildVersion + ")";
            if (isArm64e) {
                res = res + " arm64e";
            }
            return res;
        }
    }

    public List<String> getFileList() throws IOException, LockdownException {
        sendCmd(GET_FILE_LIST_CMD);
        NSDictionary response = (NSDictionary) getLockdownStream().readPlist();
        NSArray files = (NSArray) response.objectForKey("files");
        NSObject[] fs = files.getArray();
        List<String> res = new LinkedList<>();
        for (NSObject f : fs) {
            String item = f.toString();
            res.add(item);
        }
        return res;
    }

    public void fetchSymbols(String folder) throws IOException, LockdownException {
        List<String> files = getFileList();
        for (int i = 0; i < files.size(); i++) {
            if (files.get(i).contains("DriverKit")){
                logger.debug("We do not cache druverkit");
                continue;
            }
            writeToCacheFile(files.get(i),i,folder);
        }
    }

    private void writeToCacheFile(String name, int fileId, String folder) throws IOException {
        String fileName = new File(name).getName();
        String fullPath = folder + File.separator + fileName;

        logger.info("will write to File = {}, file Id = {}", fullPath, fileId);
        Files.deleteIfExists(Path.of(fullPath));
        File file = new File(fullPath);
        if (file.createNewFile()) {
            logger.info("Created new file {}, file Id = {}", fullPath, fileId);
        }
        // read and write file
        sendCmd(1);
        writeNumber(fileId);

        int fileLength = getLockdownStream().readPlistLength();

        logger.info("File = {} id = {} size = {}", fullPath, fileId, fileLength);
        int bytesRead = MAX_CHUNK;
        int currentReadSize = 0;
        byte[] buffer = new byte[MAX_CHUNK];

        try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(fullPath))) {
            while (currentReadSize < fileLength) {
                bytesRead = Math.min(fileLength - currentReadSize, MAX_CHUNK);
                buffer = getLockdownStream().getRawStream().readNBytes(bytesRead); // read everytime
                bos.write(buffer, 0, bytesRead);
                currentReadSize = bytesRead + currentReadSize;
                logger.debug(" read {} for file {} file Id {}", bytesRead, fullPath, fileId);
            }
        }
    }

    private void sendCmd(int value) throws IOException {
        writeNumber(value);
        int resp = getLockdownStream().readPlistLength();
        logger.info("response = {} cmd = {}",resp,value);

        if (resp != value) {
            logger.error("resp = {} not equal the cmd ",resp);
        }
    }

    private void writeNumber(int data) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(data);
        byte[] sendingBytes = buffer.array();
        logger.info("writeNumber = {} to device",data);

        getLockdownStream().getRawStream().write(sendingBytes);
    }
}
