package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.xiao.ios.archive.IClassInfo;
import com.xiao.ios.archive.IDirectSerialization;
import com.xiao.ios.archive.IUnarchivable;
import com.xiao.ios.archive.NSKeyedUnarchiver;

import java.util.HashMap;

public class XCTRuntimeIssueDetectionPolicy extends HashMap<String, Object> implements IClassInfo, IDirectSerialization, IUnarchivable {

    static {
        NSKeyedUnarchiver.registerClass(XCTRuntimeIssueDetectionPolicy.class);
    }

    public XCTRuntimeIssueDetectionPolicy() { }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "XCTRuntimeIssueDetectionPolicy",
                "NSObject"
        };
    }
}