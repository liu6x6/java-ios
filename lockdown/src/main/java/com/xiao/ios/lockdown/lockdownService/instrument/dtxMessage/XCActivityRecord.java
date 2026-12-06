package com.xiao.ios.lockdown.lockdownService.instrument.dtxMessage;

import com.xiao.ios.archive.IClassInfo;
import com.xiao.ios.archive.IDirectSerialization;
import com.xiao.ios.archive.IUnarchivable;

import java.util.HashMap;

public class XCActivityRecord extends HashMap<String, Object> implements IClassInfo, IDirectSerialization, IUnarchivable {

    public XCActivityRecord() { // Utility
    }

    public String[] getClassNames() {
        return new String[]{
                "XCActivityRecord",
                "NSObject"
        };
    }
}