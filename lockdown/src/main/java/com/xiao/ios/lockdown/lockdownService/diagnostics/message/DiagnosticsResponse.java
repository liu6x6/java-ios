package com.xiao.ios.lockdown.lockdownService.diagnostics.message;

import com.dd.plist.NSDictionary;
import com.google.gson.annotations.SerializedName;
import com.xiao.ios.lockdown.message.LockdownResponse;

public class DiagnosticsResponse extends LockdownResponse {

    public NSDictionary dictionary;
    @SerializedName("Status")
    public String status;

    public DiagnosticsResponse(NSDictionary dictionary) {
        super(dictionary);
        status = (dictionary.get("Status")).toString();
    }
}
