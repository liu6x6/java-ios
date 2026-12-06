package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSDictionary;

public class ReadPairRecordMessage extends RequestMessage {

    private String pairRecordID;

    public void setPairRecordID(String pairRecordID) {
        this.pairRecordID = pairRecordID;
    }

    public ReadPairRecordMessage() {
        this.messageType = MessageType.READ_PAIR_RECORD;
    }

    @Override
    public NSDictionary getMessageDictionary() {
        NSDictionary root = super.getMessageDictionary();
        root.put("PairRecordID", pairRecordID);
        return root;
    }

    @Override
    public MessageType getMessageType() {
        return MessageType.READ_PAIR_RECORD;
    }
}