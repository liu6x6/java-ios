package com.xiao.ios.lockdown;

import com.dd.plist.*;
import com.xiao.ios.lockdown.message.LockdownResponse;
import com.xiao.ios.lockdown.message.LockdownMessage;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.exceptions.DeviceScreenLockException;
//import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class LockdownStream extends ServiceStream {
   private static Logger logger = LoggerFactory.getLogger(LockdownStream.class);

    public LockdownStream(Stream stream) {
        super(stream);
    }

    public void writeLockdownMessage(LockdownMessage message) throws IOException {
        writePlist(message.getNSDictionary(), false);
    }

    public <T extends LockdownResponse> T readLockdownResponse(Class<T> classOfT) throws IOException, LockdownException, DeviceScreenLockException {
        NSObject object = readPlist();
        T response;
        if (object instanceof NSDictionary dict) {
            NSObject value = dict.get("Error");
            if (value != null &&  ((NSString)value).toString().equalsIgnoreCase("PasswordProtected")) {
                logger.error("Device has Passcode!");
                throw new DeviceScreenLockException("");
            }
        }
        try {
            response = classOfT.getDeclaredConstructor(NSDictionary.class).newInstance(object);
        } catch (Exception e) {
            throw new LockdownException(e);
        }
        return response;
    }

    public void writeLockdownMessage(NSDictionary message) throws IOException {
        writePlist(message, false);
    }

    public NSDictionary readLockdownResponse() throws IOException, LockdownException {
        NSObject object = readPlist();
        return (NSDictionary) object;
    }

    public void writeBytes(byte[] bytes) throws IOException {
        getRawStream().write(bytes);
        getRawStream().flush();

    }

    public void writePlist(NSObject plist, boolean isBinaryPlist) throws IOException {
        byte[] bytes = isBinaryPlist ? BinaryPropertyListWriter.writeToArray(plist) : plist.toXMLPropertyList().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(bytes.length);
        byte[] sendingBytes = buffer.array();
//        var hexString = HexDump.hexDump2(bytes);
//        logger.error("send to =======> \n{}",hexString);

        getRawStream().write(sendingBytes);
        getRawStream().write(bytes);
        getRawStream().flush();
    }

    public NSObject readPlist() throws IOException, LockdownException {
        int length = readPlistLength();
        return readPlist(length);
    }

    public int readBytes(byte[] d) throws IOException {
      return getRawStream().read(d);
    }

    public NSObject readPlist(int length) throws IOException, LockdownException {
        byte[] bytes = getRawStream().readNBytes(length);
        NSObject object;
        try {
            object = PropertyListParser.parse(bytes);
        } catch (Exception e) {
            throw new LockdownException(e);
        }
        return object;
    }

    public int readPlistLength() throws IOException {
        byte[] packageLengthBytes = getRawStream().readNBytes(4);
        ByteBuffer buffer = ByteBuffer.wrap(packageLengthBytes);
        buffer.order(ByteOrder.BIG_ENDIAN);
        return buffer.getInt();
    }
}
