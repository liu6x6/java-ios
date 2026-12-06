package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSDictionary;
import com.xiao.ios.usbmuxd.MuxdInfo;

public class RequestMessage extends Message {

    public RequestMessage() {
        this.messageType = MessageType.CONNECT;
    }

    @Override
    public MessageType getMessageType() {
        return MessageType.CONNECT;
    }

    @Override
    public NSDictionary getMessageDictionary() {
        NSDictionary root = super.getMessageDictionary();
        root.put("BundleID", MuxdInfo.MuxdMessage.BUNDLE_ID);
        root.put("ClientVersionString", MuxdInfo.MuxdMessage.CLIENT_VERSION_STRING);
        root.put("ProgName", MuxdInfo.MuxdMessage.PROG_NAME);
        root.put("kLibUSBMuxVersion", MuxdInfo.MuxdMessage.K_LIB_USB_MUX_VERSION);
        return root;
    }

}
