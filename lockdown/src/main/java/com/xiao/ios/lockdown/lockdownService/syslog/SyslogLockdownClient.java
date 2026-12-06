package com.xiao.ios.lockdown.lockdownService.syslog;

import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.rmi.server.ExportException;
import java.util.Arrays;

public class SyslogLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger(SyslogLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.syslog_relay";
    public static  String SHIM_SERVICE_NAME   = "com.apple.syslog_relay.shim.remote";

    private static final int BUFFER_SIZE = 4096;
    private boolean isStart = false;

    private boolean useRsdDevice;
    private InputStream inputStream;


    private SyslogLockdownClient(LockdownStream lockdownStream) {
        super(lockdownStream);
        this.useRsdDevice = true;
    }

    public SyslogLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public InputStream getInputStream() {
        return this.inputStream;
    }

    public static SyslogLockdownClient create(MuxdDeviceInfos device, RsdDevice rsdDevice) throws IOException {
        logger.info("Creating RSD lockdown stream to {}", device.getUDID());
        var host = rsdDevice.trustedRsd.address;
        var port = rsdDevice.trustedRsd.getServicePort(SyslogLockdownClient.SHIM_SERVICE_NAME);
        LockdownStream rsdLockdownStream = RSDClient.createRSDLockdownStream(host, port, "SyslogLockdownClient");
        return new SyslogLockdownClient(rsdLockdownStream);
    }

    public static SyslogLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new SyslogLockdownClient(client);
    }

    private void start() throws IOException {
        isStart = true;
        inputStream = getLockdownStream().getRawStream().getInputStream();
    }

    public void startCapturing() throws IOException {
        if (useRsdDevice) {
            startCapturingRSD();
        } else {
            start();
        }

    }

    private void startCapturingRSD() {
        try {
            sendRSDCheckin();
            start();
        } catch (IOException | LockdownException | DeviceScreenLockException e) {
            logger.error("Could not startCapturingRSD ",e);

            throw new RuntimeException(e);
        }
    }

    public void startCapturing(OutputStream out) throws IOException {
        if (useRsdDevice) {
            try {
                sendRSDCheckin();
            } catch (LockdownException | DeviceScreenLockException e) {
                logger.error("Could not send RSDCheck in",e);
                throw new RuntimeException(e);
            }
        }
        start();
        byte[] buffer = new byte[BUFFER_SIZE];
        int bytesRead;
        while (isStart && (bytesRead = inputStream.read(buffer)) != -1) {
            out.write(Arrays.copyOfRange(buffer, 0, bytesRead), 0, bytesRead);
            out.flush();
        }
    }

    // read file and write it to logFile
    public void writeToLogFile(String logFile) throws IOException {
        start();
        File target = new File(logFile);
        if (!target.exists()) {
            logger.error("logFile {} not exist", logFile);
            throw new ExportException("File not exist");
        }

        try(OutputStream outputStream = new FileOutputStream(target)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;

            while (isStart && (bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
                outputStream.flush();
            }
        }
    }

    public void readRawMessage() throws IOException {
        String string = utf8(this.inputStream);
        logger.info("readRawMessage: {}", string);
    }

    public String utf8(InputStream is) throws IOException {
        int length = 1024;
        StringBuilder chars = new StringBuilder(length);
        byte[] buffer = new byte[BUFFER_SIZE];
        int n;
        int state = 0;

        while (isStart && (n = is.read(buffer)) != -1) {
            for (int i = 0; i < n; i++) {
                if ((state = nextStateUtf8(state, buffer[i])) >= 0) {
                    chars.appendCodePoint(state);
                } else if (state == -1) { //error
                    state = 0;
                    chars.append('\uFFFD'); //replacement char
                }
            }
        }
        return chars.toString();
    }

    private static int nextStateUtf8(int currentState, byte nextByte) {
        return switch (currentState & 0xF0000000) {
            case 0 -> nextStateUtf8Case0(nextByte);
            case 0xE0000000 -> //3rd-to-last continuation byte
                    (nextByte & 0xC0) == 0x80 ? currentState << 6 | nextByte & 0x9000003F : -1;
            case 0x80000000 -> //3rd-to-last continuation byte, check overlong
                    (nextByte & 0xE0) == 0xA0 || (nextByte & 0xF0) == 0x90 ? currentState << 6 | nextByte & 0x9000003F : -1;
            case 0xD0000000 -> //3rd-to-last continuation byte, check undefined
                    (nextByte & 0xF0) == 0x80 ? currentState << 6 | nextByte & 0x9000003F : -1;
            case 0x90000000 -> //2nd-to-last continuation byte
                    (nextByte & 0xC0) == 0x80 ? currentState << 6 | nextByte & 0xC000003F : -1;
            case 0xA0000000 -> //2nd-to-last continuation byte, check overlong
                    (nextByte & 0xE0) == 0xA0 ? currentState << 6 | nextByte & 0xC000003F : -1;
            case 0xB0000000 -> //2nd-to-last continuation byte, check surrogate
                    (nextByte & 0xE0) == 0x80 ? currentState << 6 | nextByte & 0xC000003F : -1;
            case 0xC0000000 -> //last continuation byte
                    (nextByte & 0xC0) == 0x80 ? currentState << 6 | nextByte & 0x3F : -1;
            default -> -1;
        };
    }

    private static int nextStateUtf8Case0(byte nextByte) {
        if ((nextByte & 0x80) == 0) {
            return nextByte;
        } else if ((nextByte & 0xE0) == 0xC0) {
            if (nextByte == (byte) 0xC0 || nextByte == (byte) 0xC1) { //0xCO & 0xC1 are overlong
                return -1;
            } else {
                return nextByte & 0xC000001F;
            }
        } else if ((nextByte & 0xF0) == 0xE0) { //2 trailing bytes
            if (nextByte == (byte) 0xE0) { //possibly overlong
                return nextByte & 0xA000000F;
            } else if (nextByte == (byte) 0xED) { //possibly surrogate
                return nextByte & 0xB000000F;
            } else {
                return nextByte & 0x9000000F;
            }
        } else if ((nextByte & 0xFC) == 0xF0) { //3 trailing bytes
            if (nextByte == (byte) 0xF0) { //possibly overlong
                return nextByte & 0x80000007;
            } else {
                return nextByte & 0xE0000007;
            }
        } else if (nextByte == (byte) 0xF4) { //3 trailing bytes, possibly undefined
            return nextByte & 0xD0000007;
        } else {
            return -1;
        }
    }
}
