package com.xiao.ios.archive;

import com.dd.plist.NSArray;

public class NSMutableArray extends NSArray {


    @Override
    public NSMutableArray clone() {
        NSMutableArray clone = (NSMutableArray) super.clone();
        // TODO: copy mutable state here, so the clone can't change the internals of the original
        return clone;
    }
}
