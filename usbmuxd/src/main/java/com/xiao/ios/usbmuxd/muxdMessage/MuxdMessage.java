package com.xiao.ios.usbmuxd.muxdMessage;


import com.google.common.primitives.*;

public class MuxdMessage implements XMLPlistBytesConvertable {
    public Message message;
    public MuxMessageHeader header;

    private final byte[] payload;

    public MuxdMessage(Message message) {
        this.message = message;
        // The ListDevices/Connection/ are all Plist(8) Message in the Header
        int headerMessageType = message.messageType.getHeaderMessageType().getValue();
        byte[] payload = message.toXMLPropertyListBytes();
        this.payload = payload;

        MuxMessageHeader header = new MuxMessageHeader();
        header.length = payload.length + MuxMessageHeader.headerLength;
        header.message = headerMessageType;
        this.header = header;
    }

    public void updateTag(int tag) {
        this.header.tag = tag;
    }

    @Override
    public byte[] toXMLPropertyListBytes() {
        // We need to read the latest header, coz if could be updated
        return Bytes.concat(header.toBytes(), payload);
    }
}
