package com.xiao.ios;

import com.xiao.ios.usbmuxd.muxdMessage.DeviceMessage;

public interface IosDeviceEventListener {
    void deviceConnected(DeviceMessage message);
    void deviceDisconnected(DeviceMessage message);
    void devicePaired(DeviceMessage message);
}
