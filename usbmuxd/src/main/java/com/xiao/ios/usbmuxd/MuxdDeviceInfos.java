package com.xiao.ios.usbmuxd;


import com.xiao.ios.usbmuxd.muxdMessage.AttachedMessage;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MuxdDeviceInfos {

    private static final Logger logger = LoggerFactory.getLogger(MuxdDeviceInfos.class);

    private String udid;
    private int deviceId;
    private ConnectionType connectionType;

    private boolean isSimulator = false;


    public MuxdDeviceInfos(AttachedMessage message) {
        udid = patchUdid(message.properties.SerialNumber);
        deviceId = message.properties.DeviceID;
        connectionType = ConnectionType.valueOf(message.properties.ConnectionType);
    }

    public String getUDID() {
        return udid;
    }

    public int getDeviceID() {
        return deviceId;
    }

    public ConnectionType getConnectionType() {
        return connectionType;
    }

    public static String patchUdid(String udid) {
        if (udid == null || udid.length() != 24) {
            return udid;
        }
        return udid.substring(0, 8) + "-" + udid.substring(8);
    }


    public boolean isSimulator() {
        return isSimulator;
    }
}
