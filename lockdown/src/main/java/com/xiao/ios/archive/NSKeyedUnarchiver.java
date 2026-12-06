package com.xiao.ios.archive;

import com.dd.plist.*;
import com.xiao.ios.util.PlistUtils;
import com.xiao.ios.lockdown.lockdownService.instrument.dtxMessage.DTTapMessage;
import com.xiao.ios.lockdown.lockdownService.instrument.dtxMessage.XCActivityRecord;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestConfiguration17;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.HashSet;
import java.util.Map;

public class NSKeyedUnarchiver {
    private static final Logger logger = LoggerFactory.getLogger(NSKeyedUnarchiver.class);

    private NSArray objects;

    private static final HashSet<Class> customClasses = new HashSet<>();
    public static <T extends Object> void registerClass(Class<T> clazz) {
        customClasses.add(clazz);
    }

    private static Class<Object> findClass(String simpleName) {
        for (Class c : customClasses) {
//            TBD
            if (simpleName.equalsIgnoreCase("XCTestConfiguration")) {
                Class s = XCTestConfiguration17.class;
                return s;
            }

            if (c.getSimpleName().contentEquals(simpleName)) {
                return c;
            }
        }
        if ("NSSet".equalsIgnoreCase(simpleName) || "NSMutableSet".equalsIgnoreCase(simpleName)) {
            Class s = NSSet.class;
            return s;
        }
        if ("NSMutableData".equalsIgnoreCase(simpleName)) {
            Class s = NSData.class;
            return s;
        }

//        else if ("XCTRuntimeIssueDetectionPolicy".equalsIgnoreCase(simpleName)){
//            Class<NSDictionary> nsDictionaryClass = NSDictionary.class;
//            Class s = NSDictionary.class;
//            return s;
//        }

//        if ("DTSysmonTapMessage".equalsIgnoreCase(simpleName)) {
//            Class a = NSDictionary.class;
//            return a;
//        }
        return null;
    }

    static {
        registerClass(NSArray.class);
        registerClass(NSDictionary.class);
        registerClass(NSDate.class);
        registerClass(NSError.class);
        registerClass(NSString.class);
        registerClass(NSURL.class);
        registerClass(NSUUID.class);
        registerClass(NSSet.class);
        registerClass(NSNull.class);
        registerClass(NSMutableArray.class);
        registerClass(NSMutableDictionary.class);
        registerClass(NSData.class);
        registerClass(NSMutableString.class);
        registerClass(DTTapMessage.class); // DTSysmonTapMessage
        registerClass(DTSysmonTapMessage.class);
        registerClass(XCTTestIdentifier.class);
        registerClass(XCActivityRecord.class);
        registerClass(XCTestCaseRunConfiguration.class);

    }


    public static NSObject unarchive(NSObject object) {
        NSKeyedUnarchiver archiver = new NSKeyedUnarchiver();
        return archiver._unarchive(object);
    }

    private NSObject _unarchive(NSObject object) {
        if (object == null) {
            return null;
        } else if (object instanceof NSDictionary) {
            // Top
            NSArray objects = (NSArray) ((NSDictionary) object).get("$objects");
            NSObject rootNode = ((NSDictionary) ((NSDictionary) object).get("$top")).get("root");
            NSObject data = objects.objectAtIndex((int) parsePossibleUID(rootNode));

            this.objects = objects;
            return parseObject(data);
        }

        return new NSDictionary();
    }

    private Class<Object> parseClassTypeOfUID(NSNumber classTypeUID) {
        NSDictionary item = (NSDictionary) objects.objectAtIndex(classTypeUID.intValue());
        String classname =  item.get("$classname").toString();
        logger.debug(" parseClassTypeOfUID className = {}",classname);
        Class<Object>clazz = findClass(classname);
        if (clazz == null) {
            logger.error(classname + " shouldn't be null'");
        }

        return clazz;
    }

    // TODO
    private NSDate parseDate(NSDictionary data) {
        NSNumber dateNumberSince2001 = (NSNumber)data.get("NS.time");
        long dateNumberSince2001Value = dateNumberSince2001.longValue();
        Date date = new Date((dateNumberSince2001Value + 978307200L) * 1000);
        return new NSDate(date);
    }

    private String parseObjectKey(NSObject currentNodeKey) {
        // When it's from a bplist, the type would be PLIST_UID
        // When it's from a xmlplist the type would be PLIST_DICT
        int index = (int) parsePossibleUID(currentNodeKey);
        NSObject object =  objects.objectAtIndex(index);
        if (object instanceof NSNumber) {
//            logger.info("key is NSNumber");
            return object.toString();
        }
        NSString o = (NSString) object;
        return o.getContent();
    }

    public NSDictionary parseDictionary(NSDictionary data)  {

        NSDictionary newDictionary = new NSDictionary();
        NSArray dataKeys = (NSArray) data.get("NS.keys");
        NSArray dataObjects = (NSArray) data.get("NS.objects");

        if (dataKeys == null) {
            logger.error("dataKeys == null");
        }

        for (int i = 0; i < dataKeys.count(); i++) {
            NSObject keys_key = dataKeys.objectAtIndex(i);
            String key = parseObjectKey(keys_key);
            NSObject valueNode = dataObjects.objectAtIndex(i);
            NSObject value = parseUIDObject(valueNode);
            newDictionary.put(key, value);
        }

        return newDictionary;
    }

    private NSDictionary parseNSError(NSDictionary data) {

        NSDictionary newDictionary = new NSDictionary();

        NSNumber code = (NSNumber) data.get("NSCode");
        newDictionary.put("NSCode", code);
        NSObject domain = parseUIDObject(data.get("NSDomain"));
        newDictionary.put("NSDomain", domain);

        NSObject userInfo = parseUIDObject(data.get("NSUserInfo"));
        newDictionary.put("NSUserInfo", userInfo);

        return newDictionary;
    }

    private NSData parseUUID(NSDictionary data) {
        return (NSData)data.get("NS.uuidBytes");
    }

    private NSArray parseArray(NSDictionary data) {
        NSArray dataObjects = (NSArray) data.get("NS.objects");
        NSArray newArray = new NSArray(dataObjects.count());

        for (int i = 0; i < dataObjects.count(); i++) {
            NSObject node = dataObjects.objectAtIndex(i);
            newArray.setValue(i, parseUIDObject(node));
        }
        return newArray;
    }

    public NSObject parseObject(Object value)  {
        Object data = value;
        if (value instanceof UID) {
            int index = (int) parsePossibleUID(data);
            data = objects.objectAtIndex(index);
        }

        if (data instanceof NSDictionary) {
            NSObject classNode = ((NSDictionary) data).get("$class");
            long dataTypeUID = parsePossibleUID(classNode);

            Class<Object> clazz = parseClassTypeOfUID(new NSNumber(dataTypeUID));

            if (clazz.isAssignableFrom(NSMutableDictionary.class) || clazz.isAssignableFrom(NSDictionary.class)) {
                return parseDictionary((NSDictionary) data);
            } else if (clazz.isAssignableFrom(NSMutableArray.class) || clazz.isAssignableFrom(NSArray.class) || clazz.isAssignableFrom(NSSet.class)) {
                return parseArray((NSDictionary) data);
            } else if(clazz.isAssignableFrom(NSDate.class)) {
                return parseDate((NSDictionary) data);
            } else if (clazz.isAssignableFrom(NSData.class)) {
                return (NSData) ((NSDictionary) data).get("NS.data");
            } else if (clazz.isAssignableFrom(NSString.class) || clazz.isAssignableFrom(NSMutableString.class)) {
                return parseMutableString((NSDictionary) data);
            } else if (clazz.isAssignableFrom(NSError.class)) {
                return parseNSError((NSDictionary) data);
            }
            // NSNull
            else if (clazz.isAssignableFrom(NSNull.class)) {
                return null;
            }
            else {
                try {
                    Object customObject =
                            clazz.getDeclaredConstructor().newInstance();
                    return ((IUnarchivable) customObject).unarchive(objects, (Map<String, Object>) data, this);
                } catch (Exception e) {
                    logger.error("parseObject", e);
                }
            }

            return new NSArray();
        } else {
            return NSObject.fromJavaObject(data);
        }

    }

    private NSObject parseMutableString(NSDictionary object) {
        return object.get("NS.string");
    }

    public NSObject parseUIDObject(Object UIDNode) {
        long uid = parsePossibleUID(UIDNode);
        NSObject object = objects.objectAtIndex((int) uid);

        if (object instanceof NSDictionary) {
            return parseObject(object);
        } else {
            return object;
        }
    }

    private long parsePossibleUID(Object UIDObject) {
        if (UIDObject instanceof UID) {
            return PlistUtils.uidToLong((UID) UIDObject);
        } else if (UIDObject instanceof NSNumber) {
            return ((NSNumber) UIDObject).longValue();
        } else if (UIDObject instanceof NSDictionary) {
            NSObject object = ((NSDictionary) UIDObject).get("CF$UID");
            return parsePossibleUID(object);
        } else {
            return -1;
        }
    }

    public static class NodeDataType {
        public static final int dictionary = 1;
        public static final int array = 2;
        public static final int date = 3;
        public static final int data = 4;
        public static final int UID = 5;
        public static final int UUID = 6;
        public static final int string = 7;
        public static final int NSError = 8;
        public static final int customParse = 9;
        public static final int unknown = 10;
    }

}