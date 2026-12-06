package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.NSDictionary;

public class ProcessInfo {
    public String name;
    public boolean isApplication = true;
    public int pid;
    public String realAppName;
    public String path;
    public String bundleId;
    public String applicationType;


    public ProcessInfo(NSDictionary response) {
        name = response.get("CFBundleDisplayName").toString();
        path = response.get("Path").toString();
        bundleId = response.get("CFBundleIdentifier").toString();
        applicationType = response.get("ApplicationType").toString();
        pid = 0;
    }

}
