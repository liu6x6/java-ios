package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;
import com.xiao.ios.archive.IClassInfo;
import com.xiao.ios.archive.IDirectSerialization;
import com.xiao.ios.archive.IUnarchivable;
import com.xiao.ios.archive.NSKeyedUnarchiver;

import java.util.HashMap;
import java.util.Map;

public class XCTRepetitionPolicy extends HashMap<String, Object> implements IClassInfo, IDirectSerialization, IUnarchivable {

    static {
        NSKeyedUnarchiver.registerClass(XCTRepetitionPolicy.class);
    }

    public XCTRepetitionPolicy() { // Utility
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "XCTRepetitionPolicy",
                "NSObject"
        };
    }

    @Override
    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {
        NSDictionary output = new NSDictionary();
        for (Map.Entry<String, Object> entry : info.entrySet()) {
            if (entry.getKey().equals("$class")) {
                continue;
            }
            Object value = entry.getValue();
            NSObject oo;
            if (value instanceof NSNumber) {
                oo = (NSNumber) value;
            } else {
                oo = unarchiver.parseUIDObject(value);
            }
            output.put(entry.getKey(), oo);
        }
        return output;
    }
}