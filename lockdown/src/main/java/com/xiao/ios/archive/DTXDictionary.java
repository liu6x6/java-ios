package com.xiao.ios.archive;

import com.dd.plist.NSDictionary;

public class DTXDictionary extends NSDictionary implements IClassInfo {
    @Override
    public String[] getClassNames() {
        return new String[]{
                "NSDictionary",
                "NSObject",
        };
    }
}