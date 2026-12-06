package com.xiao.ios.archive;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;

import java.util.Map;

public class XCTTestIdentifier extends NSDictionary implements IClassInfo, IDirectSerialization, IUnarchivable, IPreserializeValues,IArchiverSelf {


    static {
        NSKeyedUnarchiver.registerClass(XCTTestIdentifier.class);
    }

    public long O;
    public NSArray C;

    public XCTTestIdentifier(){

    }

    public XCTTestIdentifier(long O, NSArray C) {
        this.O = O;
        this.C = C;
    }

    @Override
    public NSDictionary archive() {
        return null;
    }

    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {

        long o = 0;
        NSArray array = new NSArray();
         for (Map.Entry<String, Object> entry : info.entrySet()) {
            if (entry.getKey().equals("$class")) {
                continue;
            }
            if (entry.getKey().equals("o")){
                Object value = entry.getValue();
                NSNumber number = (NSNumber)value;
                o = number.longValue();

            }
            if (entry.getKey().equals("c")){
                Object value = entry.getValue();
                NSObject oo = unarchiver.parseUIDObject(value);
                array = (NSArray)oo;
            }
        }

        return new XCTTestIdentifier(o,array);
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "XCTTestIdentifier",
                "NSObject"
        };
    }


    @Override
    public String[] getPreserializeValues() {
        return new String[0];
    }

    @Override
    public String toString() {
        return String.format("%d, %s",O,C.toXMLPropertyList());
    }

}
