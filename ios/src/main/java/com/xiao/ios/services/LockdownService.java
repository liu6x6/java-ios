package com.xiao.ios.services;

import com.xiao.ios.common.LockdownServiceConnection;

import java.io.Closeable;
import java.io.IOException;

public class LockdownService implements Closeable {

    public final String serviceName;
    public final LockdownServiceProvider lockdownServiceProvider;

    private LockdownServiceConnection lockdownServiceConnection;

    public LockdownService(LockdownServiceProvider lockdownServiceProvider, String serviceName) {
        this.lockdownServiceProvider = lockdownServiceProvider;
        this.serviceName = serviceName;
        this.getLockdownServiceConnection();
    }

    private void getLockdownServiceConnection() {
        this.lockdownServiceConnection = this.lockdownServiceProvider.startLockdownService(this.serviceName);
    }

    @Override
    public void close() throws IOException {
        this.lockdownServiceConnection.close();
    }
}