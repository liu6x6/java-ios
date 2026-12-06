package com.xiao.ios.lockdown.lockdownService.springBoard;

import com.dd.plist.NSDictionary;

public class InterfaceOrientationRequest {

    NSDictionary getNSDictionary() {
        NSDictionary root = new NSDictionary();
        root.put("command","getInterfaceOrientation");
        return root;
    }
}
