package com.xiao.ios.usbmuxd.muxdMessage;

import org.bouncycastle.util.IPAddress;

public class DeviceProperties {
    public long ConnectionSpeed;
    public String ConnectionType;
    public int DeviceID;
    public int LocationID;
    public int ProductID;
    public String SerialNumber;
    public String UDID;
    public String USBSerialNumber;
    public String EscapedFullServiceName;
    public int InterfaceIndex;
    public byte[] NetworkAddress;

    public IPAddress iPAddress;

    public IPAddress getIPAddress() {
        if (NetworkAddress == null || NetworkAddress.length == 0) {
            return null;
        }
        return new IPAddress();
    }
}
