package com.xiao.ios.lockdown.lockdownService.instrument.dtxMessage;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.archive.IClassInfo;
import com.xiao.ios.archive.IDirectSerialization;
import com.xiao.ios.archive.IUnarchivable;
import com.xiao.ios.archive.NSKeyedUnarchiver;

import java.util.HashMap;
import java.util.Map;

public class DTTapMessage extends HashMap<String, Object> implements IClassInfo, IDirectSerialization, IUnarchivable {

    public DTTapMessage() { // Utility
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "DTTapMessage",
                "NSObject"
        };
    }

    @Override
    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {
        NSDictionary output = new NSDictionary();
        for (String key : info.keySet()) {
            if (key.equals("$class")) {
                continue;
            }
            Object value = info.get(key);// "DTTapMessagePlist"
            NSObject oo = unarchiver.parseUIDObject(value);
            output.put(key, oo);
        }
        return output;
    }
}