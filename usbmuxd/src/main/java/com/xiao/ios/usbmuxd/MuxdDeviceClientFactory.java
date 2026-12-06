package com.xiao.ios.usbmuxd;

public class MuxdDeviceClientFactory {

    static public MuxdClient create() {
        return new MuxdClient( "N/A","???");
    }

    static public MuxdClient create(String deviceId, String info) {
        return new MuxdClient(deviceId, info);
    }
}
