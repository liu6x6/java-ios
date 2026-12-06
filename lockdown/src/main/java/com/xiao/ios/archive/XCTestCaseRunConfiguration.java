package com.xiao.ios.archive;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;

import java.util.Map;

public class XCTestCaseRunConfiguration extends NSDictionary  implements IClassInfo, IDirectSerialization, IUnarchivable, IPreserializeValues,IArchiverSelf {


    static {
        NSKeyedUnarchiver.registerClass(XCTestCaseRunConfiguration.class);
    }

    public NSDictionary configuration;
    public XCTestCaseRunConfiguration(){}


    @Override
    public NSDictionary archive() {
        return null;
    }



    @Override
    public String[] getPreserializeValues() {
        return new String[0];
    }

    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {

        NSDictionary out = new NSDictionary();
        for (Map.Entry<String, Object> entry : info.entrySet()) {
            if (entry.getKey().equals("$class")) {
                continue;
            }
            if (entry.getKey().equals("configuration")){
                Object value = entry.getValue();
                NSObject oo = unarchiver.parseUIDObject(value);
                out = (NSDictionary) oo;
            }

        }
        var a = new XCTestCaseRunConfiguration();
        a.configuration = out;
        return a;
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "XCTestCaseRunConfiguration",
                "NSObject"
        };
    }

}
