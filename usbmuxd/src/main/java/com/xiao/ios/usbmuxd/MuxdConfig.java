package com.xiao.ios.usbmuxd;

public class MuxdConfig {

    private final static String MUXD_DEFAULT_HOST = "127.0.0.1";
    private final static int MUXD_DEFAULT_PORT = 27015;
    private final static String MUXD_DEFAULT_SOCKET_PATH = "/var/run/usbmuxd";


    private static int muxerPort = MUXD_DEFAULT_PORT;

    private static String muxerHost = MUXD_DEFAULT_HOST;

    private static String muxedSocket = MUXD_DEFAULT_SOCKET_PATH;


    private MuxdConfig() {
        // static only, no constructor
    }

    public static void reset() {
        muxerPort = MUXD_DEFAULT_PORT;
        muxerHost = MUXD_DEFAULT_HOST;
        muxedSocket = MUXD_DEFAULT_SOCKET_PATH;
    }

    public static int getPort() {
        return muxerPort;
    }

    public static void setPort(int muxerPort) {
        MuxdConfig.muxerPort = muxerPort;
    }

    public static String getHost() {
        return muxerHost;
    }

    public static void setHost(String muxerHost) {
        MuxdConfig.muxerHost = muxerHost;
    }

    public static String getSocketPath() {
        return muxedSocket;
    }

    public static void setSocketPath(String muxedSocket) {
        MuxdConfig.muxedSocket = muxedSocket;
    }
}
