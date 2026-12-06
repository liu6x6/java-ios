package com.xiao.ios.archive;

import com.dd.plist.*;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;


public class NSKeyedArchive {

    protected static final String VERSION = "$version";
    protected static final String ARCHIVER = "$archiver";
    protected static final String OBJECTS = "$objects";
    protected static final String TOP = "$top";
    protected static final String NULL = "$null";

    private static final int version = 100000;
    private static final String archiver = "NSKeyedArchiver";
    private final NSDictionary archive = new NSDictionary();
    protected NSDictionary top = new NSDictionary();
    private final List<NSObject> objects = new ArrayList<>();

    public NSKeyedArchive() {
        archive.put(VERSION, new NSNumber(version));
        archive.put(ARCHIVER, archiver);
        NSDictionary root = new NSDictionary();
        root.put("CF$UID", 1);
        top.put("root", root);
        objects.add(new NSString(NULL));
        archive.put(OBJECTS, new NSArray());
        archive.put(TOP, top);
    }


    public UID addObject(NSObject object) {
        long index = objects.size();
        objects.add(object);
        return new UID("null",BigInteger.valueOf(index));
    }

    public NSDictionary getArchive() {
        archive.put(OBJECTS, new NSArray(objects.toArray(NSObject[]::new)));
        return archive;
    }

    public static UID addObject(NSObject object, List<NSObject> objects) {
        long index = objects.size();
        objects.add(object);
        return new UID("null",BigInteger.valueOf(index));
    }
}

