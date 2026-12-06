package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import com.xiao.ios.archive.*;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class XCTCapabilities extends NSDictionary implements IClassInfo, IDirectSerialization, IUnarchivable, IPreserializeValues, IArchiverSelf {

    private NSDictionary capabilities_dictionry;
    static {
        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);
    }

    public XCTCapabilities() { // Utility
        capabilities_dictionry = new NSDictionary();
        put("capabilities-dictionary",new NSDictionary());
    }

    public XCTCapabilities(NSDictionary dictionary) { // Utility
        this.capabilities_dictionry = dictionary;
        put("capabilities-dictionary",capabilities_dictionry);
    }

    public NSDictionary getCapabilitiesDictionry() {
        return this.capabilities_dictionry;
    }

    @Override
    public NSObject put(String key, Object value) {
        return this.capabilities_dictionry.put(key, value);
    }

    @Override
    public NSObject get(Object key) {
        return capabilities_dictionry.get(key);
    }


    public NSDictionary archive() {
        NSDictionary output = NSKeyedArchiver.archive(this.capabilities_dictionry);

        List<NSObject> objects = new ArrayList<>(Arrays.asList(((NSArray) output.get("$objects")).getArray()));
        NSDictionary top = (NSDictionary)output.get("$top");

        UID rootUID =  (UID) top.get("root");

        NSDictionary object = new NSDictionary();
        object.put("capabilities-dictionary",rootUID);

        int capsReference = objects.size();
        objects.add(object);


        int classref = capsReference + 1;
        UID id_class = new UID("class",BigInteger.valueOf(classref));
        object.put("$class",id_class);

        NSDictionary className = new NSDictionary();
        className.put("$classes",new NSArray(
                new NSString("XCTCapabilities"),
                new NSString("NSObject")
        ));
        className.put("$classname","XCTCapabilities");

        objects.add(className);
        output.put("$objects", new NSArray(objects.toArray(NSObject[]::new)));

        UID new_rootID = new UID("root",BigInteger.valueOf(capsReference));
        top.put("root",new_rootID);

        return output;
    }

    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {

//        NSDictionary output = new NSDictionary();
//        for (Map.Entry<String, Object> entry : info.entrySet()) {
//            if (entry.getKey().equals("$class")) {
//                continue;
//            }
//            if (entry.getKey().equals("capabilities-dictionary")){
//                Object value = entry.getValue();
//                NSObject oo = unarchiver.parseUIDObject(value);
//                output.put(entry.getKey(), oo);
//            }
//
//        }

        Object value = info.get("capabilities-dictionary");
        NSObject oo = unarchiver.parseUIDObject(value);

        NSDictionary dictionary = (NSDictionary)oo;
        XCTCapabilities xctCapabilities = new XCTCapabilities(dictionary);

        return xctCapabilities;
    }

    @Override
    public String[] getPreserializeValues() {
        return new String[]{"capabilities-dictionary"};
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "XCTCapabilities",
                "NSObject"
        };
    }

    @Override
    public String toString() {
        return "XCTCapabilities { \n " +
                "capabilities-dictionary : \n"+
                capabilities_dictionry.toXMLPropertyList() + "\n" +
        "}";
    }
}