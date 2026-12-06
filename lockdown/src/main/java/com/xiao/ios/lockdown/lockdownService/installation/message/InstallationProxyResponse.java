package com.xiao.ios.lockdown.lockdownService.installation.message;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.message.LockdownResponse;

public class InstallationProxyResponse extends LockdownResponse {
    public String status;
    public int percentComplete;
    private NSString errorString;
    private NSString errorDescription;
    public NSDictionary lookupResult;

    public InstallationProxyResponse(NSDictionary dictionary) {
        super(dictionary);

        if (dictionary.containsKey("PercentComplete")) {
            percentComplete = dictionary.get("PercentComplete").toJavaObject(Integer.class);
        }

        if (dictionary.containsKey("Status")) {
            status = dictionary.get("Status").toJavaObject(String.class);
        }

        if (dictionary.containsKey("Error")) {
            errorString = (NSString) dictionary.get("Error");
        }

        if (dictionary.containsKey("ErrorDescription")) {
            errorDescription = (NSString) dictionary.get("ErrorDescription");
        }

        if (dictionary.containsKey("LookupResult")) {
            lookupResult = (NSDictionary) dictionary.get("LookupResult");
        }
    }

    public NSString getErrorString() {
        return this.errorString;
    }

    public NSString getErrorDescription() {
        return this.errorDescription;
    }
}