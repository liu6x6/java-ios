package com.xiao.ios.lockdown.lockdownService.ostrace;

import com.dd.plist.*;
import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.rmi.server.ExportException;
import java.util.*;


public class OSTraceLockdownClient extends BaseLockdownClient  {


    private static final Logger logger = LoggerFactory.getLogger(OSTraceLockdownClient.class);
    private static final String SERVICE_NAME = "com.apple.os_trace_relay";
    public static  String SHIM_SERVICE_NAME   = "com.apple.os_trace_relay.shim.remote";

    private static final int BUFFER_SIZE = 4096;
    private boolean isStart = false;

    private boolean useRsdDevice;


    protected OSTraceLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    protected OSTraceLockdownClient(LockdownStream lockdownStream) {
        super(lockdownStream);
        this.useRsdDevice = true;

    }

    public static OSTraceLockdownClient create(MuxdDeviceInfos device, RsdDevice rsdDevice) throws IOException {
        logger.info("Creating RSD lockdown stream to {}", device.getUDID());
        var host = rsdDevice.trustedRsd.address;
        var port = rsdDevice.trustedRsd.getServicePort(OSTraceLockdownClient.SHIM_SERVICE_NAME);
        LockdownStream lockdownStream1 = RSDClient.createRSDLockdownStream(host, port, "oslogLockdownClient");
        return new OSTraceLockdownClient(lockdownStream1);
    }

    public static OSTraceLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new OSTraceLockdownClient(client);
    }


    public List<Map<String,Object>> getPidList() throws IOException, LockdownException, DeviceScreenLockException {
        if (useRsdDevice) {
            sendRSDCheckin();
        }

        var result = new ArrayList<Map<String,Object>>();

        NSDictionary request = new NSDictionary();
        request.put("Request","PidList");
        getLockdownStream().writeLockdownMessage(request);
        // ignore first received unknown byte
        byte[] unknown = new byte[1];
        getLockdownStream().readBytes(unknown);
        NSDictionary resp = (NSDictionary)getLockdownStream().readPlist();
        String status = resp.get("Status").toString();
        if (status.equalsIgnoreCase("RequestSuccessful")) {
            NSDictionary payload = (NSDictionary) resp.get("Payload");
            for (String key : payload.keySet()) {
                NSDictionary app = (NSDictionary) payload.get(key);
                String appName = app.get("ProcessName").toString();
                var m = new HashMap<String,Object>();
                m.put(appName,key);
                result.add(m);
            }

        }
        else {
            logger.info("get Pid list failed");
        }


        return result;
    }

    public void syslog(OutputStream out) throws IOException, LockdownException, DeviceScreenLockException {
        int pid = -1;
        syslog(pid,out);
    }

    public void syslog(int pid,OutputStream out) throws IOException, LockdownException, DeviceScreenLockException {
        if (useRsdDevice) {
            sendRSDCheckin();
        }

        NSDictionary request = new NSDictionary();
        request.put("Request","StartActivity");
        request.put("MessageFilter",new NSNumber(65535));
        request.put("Pid", new NSNumber(pid));
        request.put("StreamFlags",new NSNumber(60));

        getLockdownStream().writeLockdownMessage(request);

        byte[] length1_byte = getLockdownStream().getRawStream().readNBytes(4);
        int lengthLength = ByteArrayUtil.readFirstInt(length1_byte);
        byte[] length2_byte = getLockdownStream().getRawStream().readNBytes(lengthLength);

        String s = HexDump.hexDump2(length2_byte);
        logger.error(s);
        byte[] reversedLength = new byte[length2_byte.length];
        for (int i = 0; i < length2_byte.length; i++) {
            reversedLength[i] = length2_byte[length2_byte.length - 1 - i];
        }
        String hexString = printHexBinary(reversedLength);
        int length = Integer.parseInt(hexString, 16);

        byte[] length3_byte = new byte[length];
        getLockdownStream().readBytes(length3_byte);


        String s2 = HexDump.hexDump2(length3_byte);
        logger.error(s2);

        NSObject object;
        try {
            object = PropertyListParser.parse(length3_byte);
        } catch (Exception e) {
            throw new LockdownException(e);
        }
        NSDictionary re = (NSDictionary) object;

        if (!re.get("Status").toString().equalsIgnoreCase("RequestSuccessful")) {
            logger.error("failed ");
            return;
        }

        isStart = true;
        while (isStart) {
             byte[] unknown = new byte[1];
            getLockdownStream().readBytes(unknown);

            byte[] length4_byte = getLockdownStream().getRawStream().readNBytes(4);
            int length4 = ByteArrayUtil.readFirstInt(length4_byte);

            // need create new object form byte[]
            byte[] line_byte = getLockdownStream().getRawStream().readNBytes(length4);

            String s_line = HexDump.hexDump2(line_byte);
            logger.error("going to parse: \n{}",s_line);
            SyslogEntry syslogEntry = SyslogEntry.fromBytes(line_byte);
            String logLine = syslogEntry.toLog();
            if (out != null) {
                logLine = logLine + "\n";
                out.write(logLine.getBytes(StandardCharsets.UTF_8));
                out.flush();
            } else {
                System.err.println(logLine);
            }

        }

    }

    public void start(OutputStream out) throws IOException, DeviceScreenLockException, LockdownException {
        isStart = true;
        syslog(out);
    }


    private void startCapturingRSD() {
        try {
            sendRSDCheckin();
            start(null);
        } catch (IOException | LockdownException | DeviceScreenLockException e) {
            logger.error("Could not startCapturingRSD ", e);

            throw new RuntimeException(e);
        }
    }

    public void writeToLogFile(String logFile) throws IOException {
        File target = new File(logFile);
        if (!target.exists()) {
            logger.error("logFile {} not exist", logFile);
            throw new ExportException("File not exist");
        }

        try(OutputStream outputStream = new FileOutputStream(target)) {
           start(outputStream);
        } catch (DeviceScreenLockException | LockdownException e) {
            logger.error("Failed to create fileSteam",e);
        }
    }

    private static final char[] HEX_CHARS = "0123456789ABCDEF".toCharArray();
    public static String printHexBinary(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            // Convert byte to unsigned int and get high/low nibbles
            int v = b & 0xFF;
            hex.append(HEX_CHARS[v >>> 4]);  // High nibble
            hex.append(HEX_CHARS[v & 0x0F]); // Low nibble
        }
        return hex.toString();
    }


}
