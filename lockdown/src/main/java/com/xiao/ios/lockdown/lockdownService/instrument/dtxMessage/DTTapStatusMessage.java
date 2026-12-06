package com.xiao.ios.lockdown.lockdownService.instrument.dtxMessage;

import com.xiao.ios.archive.IClassInfo;
import com.xiao.ios.archive.IDirectSerialization;
import com.xiao.ios.archive.IUnarchivable;

public class DTTapStatusMessage extends DTTapMessage implements IClassInfo, IDirectSerialization, IUnarchivable {

    @Override
    public String[] getClassNames() {
        return new String[]{
                "DTTapStatusMessage",
                "DTTapMessage",
                "NSObject"
        };
    }
}
