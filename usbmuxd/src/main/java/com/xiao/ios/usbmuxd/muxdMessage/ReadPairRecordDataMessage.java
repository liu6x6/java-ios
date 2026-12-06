package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;
import com.google.gson.annotations.SerializedName;

public class ReadPairRecordDataMessage extends ResultMessage {
    @SerializedName("PairRecordData")
    public PairRecordData pairRecordData;

    public ReadPairRecordDataMessage(NSDictionary dictionary) {
        NSData data = (NSData) dictionary.objectForKey("PairRecordData");
        this.pairRecordData = new PairRecordData(data.bytes());
    }
}
