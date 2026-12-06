package com.xiao.ios.archive;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTCapabilities;
import com.xiao.ios.util.PlistUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.util.*;

public class NSKeyedArchiver {
    private final NSKeyedArchive archive;

    private final HashMap<String, UID> classes = new HashMap<>();
    private static final Logger logger = LoggerFactory.getLogger(NSKeyedArchiver.class);

    public NSKeyedArchiver(Object object) {
        archive = new NSKeyedArchive();
        archiveTop(object);
    }

    public static NSDictionary archive(Object object) {
        if (object instanceof IArchiverSelf archiverSelf) {
            return archiverSelf.archive();
        }
        NSKeyedArchiver archiver = new NSKeyedArchiver(object);
        return archiver.archive.getArchive();
    }

    public void archiveTop(Object object) {
        UID root = archiveObject(object);
        archive.top.put("root", root);
    }

    private UID archiveObject(Object object) {
        if (object == null) {
            return new UID("0",BigInteger.valueOf(0));
        } else if (object instanceof Map) {
            return archiveDictionary((Map<String, Object>) object);
        } else if (object instanceof NSArray array) {
            return archiveArray(Arrays.asList(array.getArray()), array);
        } else if (object instanceof Collection) {
            return archiveArray((Collection<?>) object, object);
        } else if (object instanceof NSDate) {
            return archiveDate((NSDate) object);
        }
        return archivePrimitive(object);
    }

    private UID archiveDictionary(Map<String, Object> value) {
        NSDictionary dictionary = new NSDictionary();
        UID uid = archive.addObject(dictionary);

        boolean startsWithNS = false;
        if (value instanceof ISecureCoding) {
            startsWithNS = true;
        } else {
            for (String key : value.keySet()) {
                if (key.startsWith("NS.")) {
                    startsWithNS = true;
                    break;
                }
            }
        }

        if (!startsWithNS) {
            NSArray keysArray = new NSArray();
            for (String k : value.keySet()) {
//                keysArray.add(archiveObject(k));
                keysArray = PlistUtils.arrayAdd(keysArray, archiveObject(k));
            }

            dictionary.put("NS.keys", keysArray);
            List<UID> list = new ArrayList<UID>();
            NSArray objectArray = new NSArray();
            Object[] values = value.values().toArray();
            for (int i = 0; i < values.length; i++) {
                NSObject v = archiveObject(values[i]);
//                objectArray.add(v);
                objectArray = PlistUtils.arrayAdd(objectArray,v);
            }
//            objectArray = new NSArray(values);
            dictionary.put("NS.objects", objectArray);
            UID classUID = archiveClass(value);
            dictionary.put("$class", classUID);
        } else {
            Object[] sortedKeys = Arrays.stream(value.keySet().toArray()).sorted().toArray();
            HashMap<String, UID> archivingValues = new HashMap<>();
            if (value instanceof IPreserializeValues) {
                String[] values = ((IPreserializeValues)value).getPreserializeValues();
                for (String keyKey : values) {
                    Object v = value.get(keyKey);
                    if (v != null && !(v instanceof NSNumber) && !(v instanceof Boolean) && !(v instanceof NSUUID)) {
                        archivingValues.put(keyKey, archiveObject(v));
                    }
                }
            }

            boolean classIsAdded = false;
            for (Object kk : sortedKeys) {
                String k = (String) kk;
                if (archivingValues.containsKey(k)) {
                    dictionary.put(k, archivingValues.get(k));
                    continue;
                }

                if (k.equals("$class")) {
                    UID classUID = archiveClass(value);
                    classIsAdded = true;
                    continue;
                }
                Object v = value.get(k);
                if (v == null) {
                    dictionary.put(k, new UID("0",BigInteger.valueOf(0)));
//                } else if (v instanceof NSUUID) {
//                    dictionary.put(k, archiveObject(v));
                } else if (v instanceof NSDictionary || v instanceof NSArray || v instanceof Collection) {
                    dictionary.put(k, archiveObject(v));
                } else if (v instanceof NSNumber) {
                    dictionary.put(k, v);
                } else if (value instanceof IDirectSerialization || v instanceof Boolean) {
                    dictionary.put(k, v);
                } else {
                    dictionary.put(k, archiveObject(v));
                }
            }

            UID classUID = archiveClass(value);
            dictionary.put("$class", classUID);
        }
        return uid;
    }

    private UID archiveArray(Collection<?> array, Object source) {
        NSDictionary dictionary = new NSDictionary();
        UID uid = archive.addObject(dictionary);

        NSArray newArray = new NSArray(array.size());
        int index = 0;
        for (Object o : array) {
            newArray.setValue(index++, archiveObject(o));
        }
        dictionary.put("NS.objects", newArray);

        UID classUID = archiveClass(source);
        dictionary.put("$class", classUID);
        return uid;
    }

    private UID archiveDate(NSDate date) {
        return archive.addObject(date);
    }

    private UID archivePrimitive(Object d) {
        NSObject object = NSObject.fromJavaObject(d);
        return archive.addObject(object);
    }

    private UID archiveClass(Object object) {

        String classname = object.getClass().getSimpleName();
        if (!classes.containsKey(classname)) {
            if (object instanceof IClassInfo) {
                NSDictionary value = new NSDictionary();
                String[] cn = ((IClassInfo) object).getClassNames();

                value.put("$classname", cn[0]);
                NSObject[] classnames = new NSObject[cn.length];
                for (int i = 0; i < cn.length; i++) {
                    NSString string = new NSString(cn[i]);
                    classnames[i] = string;
                }
                NSArray classnamesArray = new NSArray(classnames);

                UID classUID = archive.addObject(value);
                value.put("$classes", classnamesArray);
                classes.put(classname, classUID);
            } else if (object instanceof NSMutableArray) {
                NSDictionary value = new NSDictionary();
                value.put("$classname", classname);

                NSArray classnames = new NSArray(new NSString("NSMutableArray"),
                        new NSString("NSArray"),new NSString("NSObject"));
//                classnames.add("NSMutableArray");
//                classnames.add("NSArray");
//                classnames.add("NSObject");
                UID classUID = archive.addObject(value);
                value.put("$classes", classnames);
                classes.put(classname, classUID);
            } else if (object instanceof NSArray) {
                NSDictionary value = new NSDictionary();
                value.put("$classname", classname);
                NSArray classnames = new NSArray(new NSString("NSArray"),
                        new NSString("NSObject"));
//                classnames.add("NSArray");
//                classnames.add("NSObject");
                value.put("$classes", classnames);
                UID classUID = archive.addObject(value);
                classes.put(classname, classUID);
            } else if (object instanceof NSMutableDictionary) {
                NSDictionary value = new NSDictionary();
                value.put("$classname", classname);
                NSArray classnames = new NSArray(new NSString("NSMutableDictionary"),
                        new NSString("NSDictionary"), new NSString("NSObject"));
//                classnames.add("NSMutableDictionary");
//                classnames.add("NSDictionary");
//                classnames.add("NSObject");
                value.put("$classes", classnames);
                UID classUID = archive.addObject(value);
                classes.put(classname, classUID);
            } else if (object instanceof NSDictionary) {
                NSDictionary value = new NSDictionary();
                value.put("$classname", classname);
                NSArray classnames = new NSArray(new NSString("NSDictionary"),
                        new NSString("NSObject"));
//                classnames.add("NSDictionary");
//                classnames.add("NSObject");
                value.put("$classes", classnames);
                UID classUID = archive.addObject(value);
                classes.put(classname, classUID);
            } else if (object instanceof NSDate) {
                NSDictionary value = new NSDictionary();
                value.put("$classname", classname);
                NSArray classnames = new NSArray(new NSString("NSDate"),
                        new NSString("NSObject"));
//                classnames.add("NSDate");
//                classnames.add("NSObject");
                value.put("$classes", classnames);
                UID classUID = archive.addObject(value);
                classes.put(classname, classUID);
            }
        }
        return classes.get(classname);
    }

    public static NSDictionary buildClassDict(List<String> list) {
        NSDictionary className = new NSDictionary();
        NSArray array = new NSArray(list.size());
        for (int i = 0; i < list.size(); i++) {
            array.setValue(i, list.get(i));
        }
        className.put("$classes",array);
        className.put("$classname",list.get(0));

        return className;
    }

    // add new static way just like go
    // 1 rewrite all
    // reuse the old code asap
    public static UID archive(Object object, List<NSObject> objects) {
        if (isPrimitiveObject(object)) {
//            UID classUId =  NSKeyedArchive.addObject((NSObject) object,objects);
//            return classUId;
            int index = objects.size();
            objects.add(NSObject.fromJavaObject(object));
            return new UID("",BigInteger.valueOf(index));

        }
        else if (object instanceof NSArray array) {
            return serializeArray(array,objects);
        }
        else if (object instanceof XCTCapabilities xctCapabilities) {
            return archiveXCTCapabilities(xctCapabilities,objects);
        }
        else if (object instanceof NSURL nsurl) {
            return archiveNSURL(nsurl,objects);
        }
        else if (object instanceof NSUUID nsuuid) {
            return archiveNSUUID(nsuuid,objects);
        }

        else if (object instanceof NSDictionary dictionary) {
            return serializeDictionary(dictionary,objects);
        }


        logger.error("could not archive object = {}",object);
        return null;

    }

//    TBD for other type
    public static boolean isPrimitiveObject(Object o) {
        if (o instanceof NSString) {
            return true;
        } else if (o instanceof NSNumber) {
            return true;
        }

        return false;
    }

    public static UID serializeArray(NSArray array, List<NSObject> objects) {
        NSDictionary arrayDict = new NSDictionary();
        int arrayObjectIndex  = objects.size();
        objects.add(arrayDict);
        int classDefinitionIndex = objects.size();
        NSDictionary arrayclass = buildClassDict(List.of("NSArray", "NSObject"));
        objects.add(arrayclass);
        arrayDict.put("$class",new UID("class",BigInteger.valueOf(classDefinitionIndex)));
        NSArray itemRefs = new NSArray(array.count());

        for (int i = 0; i < array.count(); i++) {
            var item = array.objectAtIndex(i);
            var uid = archive(item,objects);
            itemRefs.setValue(i, uid);
        }
        arrayDict.put("NS.objects",itemRefs);
        UID result = new UID("",BigInteger.valueOf(arrayObjectIndex));
        return result;
    }

    public static UID serializeMutableArray(NSArray array, List<NSObject> objects) {
        NSDictionary arrayDict = new NSDictionary();
        int arrayObjectIndex  = objects.size();
        objects.add(arrayDict);
        int classDefinitionIndex = objects.size();
        NSDictionary arrayclass = buildClassDict(List.of("NSMutableArray","NSArray", "NSObject"));
        objects.add(arrayclass);
        arrayDict.put("$class",new UID("class",BigInteger.valueOf(classDefinitionIndex)));
        NSArray itemRefs = new NSArray(array.count());

        for (int i =0; i < array.count();i++) {
            var item = array.objectAtIndex(i);
            var uid = archive( item,objects);
            itemRefs.setValue(i, uid);
        }
        arrayDict.put("NS.objects",itemRefs);
        UID result = new UID("",BigInteger.valueOf(arrayObjectIndex));
        return result;
    }

    public static UID serializeSet(NSSet set, List<NSObject> objects) {
        NSDictionary arrayDict = new NSDictionary();
        int arrayObjectIndex  = objects.size();
        objects.add(arrayDict);
        int classDefinitionIndex = objects.size();
        NSDictionary arrayclass = buildClassDict(List.of("NSSet", "NSObject"));
        objects.add(arrayclass);
        arrayDict.put("$class",new UID("class",BigInteger.valueOf(classDefinitionIndex)));
        NSArray itemRefs = new NSArray(set.count());

        NSObject[] nsObjects = set.allObjects();
        for (int i =0; i < set.count();i++) {
            var item = nsObjects[i];
            var uid = archive( item,objects);
            itemRefs.setValue(i, uid);
        }
        arrayDict.put("NS.objects",itemRefs);
        UID result = new UID("",BigInteger.valueOf(arrayObjectIndex));
        return result;
    }


    public static UID serializeDictionary(NSDictionary dictionary, List<NSObject> objects) {
        NSDictionary dictDict = new NSDictionary();
        var dictionaryRef = objects.size();
        objects.add(dictDict);

        int index = objects.size();
        NSDictionary classDict = buildClassDict(List.of("NSDictionary", "NSObject"));
        objects.add(classDict);
        dictDict.put("$class", new UID("",BigInteger.valueOf(index)));

         var keys = dictionary.allKeys();
         NSArray keyRefs = new NSArray(keys.length);
         for (int i = 0; i< keys.length; i++) {
             var key =  keys[i];
             var uid_k =  archive(new NSString(key),objects);
             keyRefs.setValue(i, uid_k);
         }
         dictDict.put("NS.keys",keyRefs);

        NSArray valueRefs = new NSArray(keys.length);
        for (int i = 0; i< keys.length; i++) {
            var key =  keys[i];
            var value = dictionary.get(key);

            var uid_v =  archive(value,objects);
            valueRefs.setValue(i, uid_v);

        }

        dictDict.put("NS.objects",valueRefs);

        UID result = new UID("", BigInteger.valueOf(dictionaryRef));
        return result;

    }

    public static UID archiveNSURL(NSURL nsurl, List<NSObject> objects) {
        NSDictionary object = new NSDictionary();

        object.put("NS.base", new UID("",BigInteger.valueOf(0)));
        int urlReference = objects.size();
        objects.add(object);
        var classref = urlReference + 1;
        var classUid = new UID("class",BigInteger.valueOf(classref));
        object.put("$class",classUid);
        objects.add(buildClassDict(List.of("NSURL", "NSObject")));
        int pathRef = classref + 1;

        object.put("NS.relative", new UID("",BigInteger.valueOf(pathRef)));
        objects.add(new NSString("file://" + nsurl.getRelative()));
        return new UID("",BigInteger.valueOf(urlReference));

    }


    public static UID archiveNSUUID(NSUUID nsuuid, List<NSObject> objects) {
        NSDictionary object = new NSDictionary();
        object.put("NS.uuidbytes",nsuuid.getUuidBytes());
        var uuidReference = objects.size();
        objects.add(object);
        var classref = uuidReference + 1;
        object.put("$class",new UID("",BigInteger.valueOf(classref)));
        objects.add(buildClassDict(List.of("NSUUID", "NSObject")));

        return new UID("",BigInteger.valueOf(uuidReference));

    }

    public static UID archiveXCTCapabilities(XCTCapabilities xctCapabilities, List<NSObject> objects) {

        NSDictionary object = new NSDictionary();

        UID dictRef = serializeDictionary(xctCapabilities.getCapabilitiesDictionry(),objects);
        object.put("capabilities-dictionary",dictRef);

        int capsReference = objects.size();
        objects.add(object);

        int classref = capsReference + 1;
        UID id_class = new UID("class",BigInteger.valueOf(classref));
        object.put("$class",id_class);

       objects.add(buildClassDict(
                List.of("XCTCapabilities",
                        "NSObject")
        ));

        return new UID("",BigInteger.valueOf(capsReference));
    }

}
