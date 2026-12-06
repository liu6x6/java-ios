package com.xiao.ios.services;

import com.xiao.ios.common.LockdownServiceConnection;

public interface LockdownServiceProvider extends AutoCloseable {

    public abstract String getDeviceUDID();

    public abstract String getProductType();

    public abstract String getProductVersion();

    public abstract LockdownServiceConnection startLockdownService(String serviceName);

}