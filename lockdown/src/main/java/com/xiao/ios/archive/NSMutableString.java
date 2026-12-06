package com.xiao.ios.archive;

import com.dd.plist.NSDictionary;

public class NSMutableString extends NSDictionary implements IClassInfo, IDirectSerialization {
    private final String content;

    public NSMutableString(String content) {
        this.content = content;
        put("NS.string", content);
    }

    @Override
    public String[] getClassNames() {
        return new String[]{"NSMutableString", "NSString", "NSObject"};
    }
}
