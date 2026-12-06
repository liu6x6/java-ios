package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSDictionary;

public class ListenMessage extends RequestMessage {
    public int ConnType;

    public ListenMessage() {
        this.messageType = MessageType.LISTEN;
    }

    public NSDictionary getMessageDictionary () {
//        NSDictionary roots = super.getMessageDictionary();
//        roots.put("ConnType", 1);
//        roots.put("kLibUSBMuxVersion", 3);
//        roots.put("essageType", this.messageType.getRawValue());

        NSDictionary roots = new NSDictionary();
        roots.put("ClientVersionString", "device_listener");
        roots.put("MessageType", "Listen");
        roots.put("ProgName", "libusbmuxd");
        return roots;
    }
}
