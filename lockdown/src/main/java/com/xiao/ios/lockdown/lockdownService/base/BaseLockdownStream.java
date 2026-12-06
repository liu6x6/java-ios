package com.xiao.ios.lockdown.lockdownService.base;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.lockdown.message.LockdownMessage;
import com.xiao.ios.lockdown.message.LockdownResponse;
import com.xiao.ios.exceptions.DeviceScreenLockException;

import java.io.Closeable;
import java.io.IOException;

public abstract class BaseLockdownStream implements Closeable {
    private final LockdownStream lockdownStream;

    protected BaseLockdownStream(LockdownStream lockdownStream) {
        this.lockdownStream = lockdownStream;
    }

    protected final void writeLockdownMessage(LockdownMessage message) throws IOException {
        lockdownStream.writeLockdownMessage(message);
    }
    protected final void writeLockdownMessage(NSDictionary message) throws IOException {
        lockdownStream.writeLockdownMessage(message);
    }

    protected final void writePlist(NSObject plist, boolean isBinaryPlist) throws IOException {
        lockdownStream.writePlist(plist, isBinaryPlist);
    }

    protected final NSDictionary readLockdownResponse() throws IOException, LockdownException {
        return lockdownStream.readLockdownResponse();
    }

    protected final <T extends LockdownResponse> T readLockdownResponse(Class<T> classOfT) throws IOException, LockdownException, DeviceScreenLockException {
        return lockdownStream.readLockdownResponse(classOfT);
    }

    protected final NSObject readPlist() throws IOException, LockdownException {
        return lockdownStream.readPlist();
    }

    protected final NSObject readPlist(int length) throws IOException, LockdownException {
        return lockdownStream.readPlist(length);
    }

    protected final int readPlistLength() throws IOException {
        return lockdownStream.readPlistLength();
    }

    @Override
    public void close() throws IOException {
        lockdownStream.close();
    }
}
