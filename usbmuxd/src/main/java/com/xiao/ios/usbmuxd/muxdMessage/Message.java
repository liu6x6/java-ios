package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSDictionary;
import com.google.gson.annotations.SerializedName;

import java.nio.charset.StandardCharsets;

public class Message implements IMessage, XMLPlistBytesConvertable{
    @SerializedName("MessageType")
    public MessageType messageType = MessageType.NONE;

    public Message() { // Utility
    }

    @Override
    public MessageType getMessageType() {
        return messageType;
    }

    public NSDictionary getMessageDictionary() {
        NSDictionary root = new NSDictionary();
        root.put("MessageType", this.messageType.getMessageType());
        return root;
    }

    public byte[] toXMLPropertyListBytes() {
        return getMessageDictionary().toXMLPropertyList().getBytes(StandardCharsets.UTF_8);
    }
}
