package com.xiao.ios.lockdown;

import com.xiao.ios.usbmuxd.MuxdInfo;

public class LockdownServiceDescriptor {

    public final int port;
    public final String serviceName;
    public final boolean enableServiceSSL;

    public static final LockdownServiceDescriptor defaultServerDescriptor = new LockdownServiceDescriptor(MuxdInfo.LOCKDOWN_PORT,false);

    private LockdownServiceDescriptor(int port, boolean enableServiceSSL) {
        this(port, "default", enableServiceSSL);
    }

    public LockdownServiceDescriptor(int port, String serviceName, boolean enableServiceSSL) {
        super();
        this.port = port;
        this.serviceName = serviceName;
        this.enableServiceSSL = enableServiceSSL;
    }
}
