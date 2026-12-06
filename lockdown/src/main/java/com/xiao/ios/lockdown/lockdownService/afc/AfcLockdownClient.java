package com.xiao.ios.lockdown.lockdownService.afc;

import com.xiao.ios.lockdown.lockdownService.afc.message.AFCMessage;
import com.xiao.ios.lockdown.lockdownService.afc.message.DeviceInfo;
import com.xiao.ios.lockdown.lockdownService.afc.message.FileInfo;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AfcLockdownClient extends BaseLockdownClient implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(AfcLockdownClient.class);

    private static final String SERVICE_NAME = "com.apple.afc";
    private static final String NOT_SUPPORTED = "Not supported";
    private final AFCStream serviceStream;

    public AfcLockdownClient(BaseLockdownClient lockdownClient) {
        super(lockdownClient);
        serviceStream = new AFCStream(getLockdownStream().getRawStream());
    }

    public AfcLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
        serviceStream = new AFCStream(getLockdownStream().getRawStream());
    }

    private AfcLockdownClient(LockdownStream lockdownStream) {
        super(lockdownStream);
        serviceStream = new AFCStream(getLockdownStream().getRawStream());
    }

    public static AfcLockdownClient create(MuxdDeviceInfos device) throws DeviceScreenLockException {
        return create(device, MuxdDeviceClientFactory.create(device.getUDID(), "AfcLockdownClient"));
    }

    public static AfcLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new AfcLockdownClient(client);
    }

    public static AfcLockdownClient create(LockdownClient lockdownClient) {
        return new AfcLockdownClient(lockdownClient);
    }

    public static AfcLockdownClient create(LockdownStream lockdownStream) {
        return new AfcLockdownClient(lockdownStream);
    }

    public boolean startHandshake() {
        return true;
    }

    public DeviceInfo getDeviceInfo() throws IOException {
        serviceStream.send(AFC.Operations.GET_DEVINFO, null, null);
        AFCMessage message = serviceStream.receiveAFCMessage();
        String payload = new String(message.extraData, StandardCharsets.UTF_8);
        String[] items = payload.split(AFC.SEPARATOR);
        return new DeviceInfo(items);
    }

    public String tree(String dir) throws IOException, AFCException {
        return buildDirectoryTree(dir,dir,"");
    }

    private  String buildDirectoryTree(String dir, String name,String indent) throws IOException, AFCException {
        StringBuilder sb = new StringBuilder();
        sb.append(indent).append("+--").append(name).append("/\n");
        List<String> files = readDirectory(dir);
        if (files != null) {
            for (String file : files) {
                if (file.equals(".") || file.equals("..")) {
                    continue;
                }
                var f = dir + "/" + file;
                FileInfo fileInfo = readFileInfo(f);
                if (fileInfo.isDir()) {
                    sb.append(buildDirectoryTree(f, file, indent + "|  "));
                } else {
                    sb.append(indent).append("|  +--").append(file).append("\n");
                }
            }
        }
        return sb.toString();
    }

    public List<String> readDirectory(String dir) throws IOException {
        byte[] filePathBytes = dir.getBytes();
        long l = filePathBytes.length + AFCHeader.HEADER_SIZE;

        AFCHeader  header = new AFCHeader(serviceStream.packetNum,AFC.Operations.READ_DIR,l,l);
        AFCMessage afcMessage = new AFCMessage(header,filePathBytes,null);
        serviceStream.send(afcMessage);
        AFCMessage message = serviceStream.receiveAFCMessage();
        String data = new String(message.extraData, StandardCharsets.UTF_8);
        String[] items = data.split(AFC.SEPARATOR);
        return Arrays.asList(items);
    }

    public Boolean renamePath(String from, String to) throws IOException {
        byte[] fromBytes = from.getBytes();
        byte[] toBytes = to.getBytes();
        ByteBuffer buffer = ByteBuffer.allocate(fromBytes.length + toBytes.length + 1);
        buffer.put(fromBytes);
        buffer.put(new byte[1]);
        buffer.put(toBytes);
        serviceStream.send(AFC.Operations.RENAME_PATH, buffer.array(), null);
        serviceStream.receiveAFCMessage();
        return true;
    }

    public List<String> makeDirectory(String path) throws IOException {
        serviceStream.send(AFC.Operations.MAKE_DIR, path.getBytes(), null);
        AFCMessage message = serviceStream.receiveAFCMessage();
        String data = new String(message.data, StandardCharsets.UTF_8);
        String[] items = data.split(AFC.SEPARATOR);
        return Arrays.asList(items);
    }


    public FileInfo readFileInfo(String path) throws IOException, AFCException {
        serviceStream.send(AFC.Operations.GET_FILE_INFO, path.getBytes(), null);
        AFCMessage message = serviceStream.receiveAFCMessage();
        if (message.isStatusMessage()) {
            throw new AFCException("status code is " + message.getDataLongValue() + " Usually is 8 means can't find this file");
        } else if (message.isDataMessage()) {
            throw new AFCException("Should return DATA Type here");
        }
//        String payload = new String(message.extraData, StandardCharsets.UTF_8);
//        String[] items = payload.split(AFC.SEPARATOR);
//        return new FileInfo(items);
        Map<String,String> dict = listToDict(message.extraData);
        return new FileInfo(dict);
    }

    public Map<String, String> listToDict(byte[] d) {
         String decodedString = new String(d, StandardCharsets.UTF_8);

        String[] parts = decodedString.split("\0");

        // Remove the last empty element if it exists
        if (parts.length > 0 && parts[parts.length - 1].isEmpty()) {
            String[] temp = new String[parts.length - 1];
            System.arraycopy(parts, 0, temp, 0, parts.length - 1);
            parts = temp;
        }


        if (parts.length % 2 != 0) {
            throw new IllegalArgumentException("The input data does not contain an even number of elements.");
        }

        // Create a map to store the key-value pairs
        Map<String, String> result = new HashMap<>();

        // Iterate over the parts and populate the map
        for (int i = 0; i < parts.length; i += 2) {
            result.put(parts[i], parts[i + 1]);
        }

        return result;
    }

    public void removePath(String filePath) throws IOException {
        byte[] filePathBytes = filePath.getBytes();
        ByteBuffer buffer = ByteBuffer.allocate(filePathBytes.length);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(filePathBytes);
        serviceStream.send(AFC.Operations.REMOVE_PATH, buffer.array(), null);
        serviceStream.receiveAFCMessage();
    }

    public long openFile(String filePath, /*AFC.FileModes*/ int modes) throws IOException {
        byte[] filePathBytes = filePath.getBytes();
        ByteBuffer buffer = ByteBuffer.allocate(filePathBytes.length + 8 + 1);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(modes);
        buffer.put(filePath.getBytes());
        buffer.put(new byte[0]);
        serviceStream.send(AFC.Operations.FILE_OPEN, buffer.array(), null);
        AFCMessage message = serviceStream.receiveAFCMessage();
        if (!message.isFileOpenResult()) {

            throw new IOException("Fail on open file: " + filePath + " in mode: " + modes);
        }
        return message.getDataLongValue();
    }

    public boolean writeFile(long fileHandle, byte[] bytes) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(fileHandle);
        serviceStream.send(AFC.Operations.FILE_WRITE, buffer.array(), bytes);
        AFCMessage message = serviceStream.receiveAFCMessage();
        if (!message.isStatusMessage()) {
            throw new IOException("Fail on write file fd is " + fileHandle);
        }
        if (message.getDataLongValue() != AFC.Errors.SUCCESS) {
            throw new IOException("Fail on write file fd is " + fileHandle);
        }
        return true;
    }

    public int readFile(long fileHandle, byte[] readBuffer) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(fileHandle);
        buffer.putLong(readBuffer.length);

        serviceStream.send(AFC.Operations.FILE_READ, buffer.array(), null);
        AFCMessage message = serviceStream.receiveAFCMessage();

        if (message.isDataMessage()) {
            return -1;
        }

        if (message.extraData == null) {
            return -1;
        }

        if (message.extraData.length == 0) {
            return -1;
        }

        System.arraycopy(message.extraData, 0, readBuffer, 0, message.extraData.length);
        return message.extraData.length;
    }

    public void closeFile(long fileHandle) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(fileHandle);
        serviceStream.send(AFC.Operations.FILE_CLOSE, buffer.array(), null);
         serviceStream.receiveAFCMessage();
    }

//    TBD?
    public boolean isFileExist(String name) {
        logger.info("Checking file exist? {}", name);
        return false;
    }

    public void lockFile(long fileHandle, int lockFlags) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(16);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(fileHandle);
        buffer.putLong(lockFlags);
        serviceStream.send(AFC.Operations.FILE_LOCK, buffer.array(), null);
        AFCMessage message = serviceStream.receiveAFCMessage();
        String payload = new String(message.extraData, StandardCharsets.UTF_8);
        logger.info("LockFile: payload = {}", payload);
    }

    // millseconds
    public boolean modifyFileTime(String filePath, long timestamp) throws IOException, AFCException {
        byte[] filePathBytes = filePath.getBytes();
        ByteBuffer buffer = ByteBuffer.allocate(filePathBytes.length + 8);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(timestamp * 1000000);
        buffer.put(filePath.getBytes());
        serviceStream.send(AFC.Operations.SET_FILE_MOD_TIME, buffer.array(), null);
        AFCMessage message = serviceStream.receiveAFCMessage();
        if (!message.isStatusMessage()) {
            throw new AFCException("should be status message here");
        }

        if (message.getDataLongValue() != AFC.Errors.SUCCESS) {
            throw new AFCException("wrong status for modifying file time, status is " + message.getDataLongValue());
        }
        return true;
    }

    public boolean uploadFile(String filePath, byte[] fileData) throws IOException {
        removePath(filePath);
        long fileHandle = openFile(filePath, AFC.FileModes.WRITE);
        boolean rs = writeFile(fileHandle, fileData);
        closeFile(fileHandle);
        return rs;
    }

    public boolean writeFile(String filePath, byte[] fileData) throws IOException {
        long fileHandle = openFile(filePath, AFC.FileModes.WRITE);
        boolean rs = writeFile(fileHandle, fileData);
        closeFile(fileHandle);
        return rs;
    }

    public OutputStream createUploadFileStream(String filePath) throws IOException {
        long fileHandle = openFile(filePath, AFC.FileModes.WRITE);

        return new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                throw new IOException(NOT_SUPPORTED);
            }

            @Override
            public void write(byte[] b, int off, int len) throws IOException {
                if(off!=0) {
                    throw new IOException(NOT_SUPPORTED);
                }
                writeFile(fileHandle, b);
            }

            @Override
            public void write(byte[] b) throws IOException {
                writeFile(fileHandle, b);
            }

            @Override
            public void close() throws IOException {
                closeFile(fileHandle);
            }
        };
    }

    public InputStream createDownloadFileStream(String filePath) throws IOException {
        long fileHandle = openFile(filePath, AFC.FileModes.READ_ONLY);

        return new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException(NOT_SUPPORTED);
            }

            @Override
            public int read(byte[] b) throws IOException {
                return readFile(fileHandle, b);
            }

            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                throw new IOException(NOT_SUPPORTED);
            }

            @Override
            public void close() throws IOException {
                closeFile(fileHandle);
            }

            @Override
            public boolean markSupported() {
                return false;
            }
        };
    }

    @Override
    public void close() throws IOException {
        serviceStream.close();
        super.close();
    }
}
