package com.xiao.ios.remote;

@FunctionalInterface
public interface DeviceTunnel extends AutoCloseable {
    @Override
    void close();
}
