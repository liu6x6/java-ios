package com.xiao.ios.usbmuxd;

import org.apache.commons.lang.SystemUtils;

import java.nio.file.Paths;

public final class MuxdInfo {

    private MuxdInfo() { // Utility
    }

    public static final String DEFAULT_MUXER_SOCKET_FILE = "/var/run/usbmuxd";
    public static final String LOCKDOWN_SERVICE_NAME = "com.apple.mobile.lockdown";
    public static final int LOCKDOWN_PORT = 62078;

    public static class LockDownPath {
        private LockDownPath() {}
        public static final String WIN = Paths.get(System.getProperty("ProgramData"), "Apple\\Lockdown").toString();
        public static final String LINUX = "/var/lib/lockdown/";
        public static final String MAC = "/var/db/lockdown/";

        public static String getLockDownPath() {
            if (SystemUtils.IS_OS_WINDOWS) {
                return WIN;
            }
            else if (SystemUtils.IS_OS_LINUX) {
                return LINUX;
            }
            return MAC;
        }
    }

    public static class MuxdMessage {
        private MuxdMessage() {}
        public static final String BUNDLE_ID = "com.apple.iTunes";
        public static final String CLIENT_VERSION_STRING = "usbmuxd-374.70";
        public static final String PROG_NAME = "iTunes";
        public static final int K_LIB_USB_MUX_VERSION = 3;
    }

    public static class LockdownMessage {
        private LockdownMessage() {}
        public static final String LABEL = "iTunes";
        public static final String PROTOCOL_VERSION = "2";
    }
}
