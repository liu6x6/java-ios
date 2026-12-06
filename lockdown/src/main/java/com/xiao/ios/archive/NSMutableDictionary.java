package com.xiao.ios.archive;

import com.dd.plist.NSDictionary;

public class NSMutableDictionary extends NSDictionary implements IClassInfo {
    @Override
    public String[] getClassNames() {
        return new String[]{
                "NSMutableDictionary",
                "NSDictionary",
                "NSObject",
        };
    }
}
