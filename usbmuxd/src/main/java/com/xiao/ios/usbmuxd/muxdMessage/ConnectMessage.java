package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;

public class ConnectMessage extends RequestMessage {
    public int deviceID;
    public short port;

    public ConnectMessage(short port) {
        this.messageType = MessageType.CONNECT;
        this.port = port;
    }

    @Override
    public MessageType getMessageType() {
        return MessageType.CONNECT;
    }

    @Override
    public NSDictionary getMessageDictionary() {
        NSDictionary rs = super.getMessageDictionary();
        rs.put("DeviceID", new NSNumber(deviceID));
        short bigEndianPort = (short) (((char) (port >> 8) & 0xFF) | (char) ((port & 0xFF) << 8));
        rs.put("PortNumber", bigEndianPort);
        return rs;
    }
}
