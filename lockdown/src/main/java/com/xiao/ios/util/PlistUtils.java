package com.xiao.ios.util;

import com.dd.plist.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;

import java.util.Map;

public class PlistUtils {

    private static final Logger logger = LoggerFactory.getLogger(PlistUtils.class);

    private PlistUtils() { // Utility
    }

    public static byte[] toBytes(NSDictionary ns) throws IOException {
        return BinaryPropertyListWriter.writeToArray(ns);
    }

    public static NSDictionary plist(InputStream is) {
        try {
            return (NSDictionary) PropertyListParser.parse(is);
        } catch (Exception e) {
            logger.error("plist(InputStream)", e);
        }
        return new NSDictionary();
    }

    public static NSDictionary plist(byte[] b) {
        try {
            return (NSDictionary) PropertyListParser.parse(b);
        } catch (Exception e) {
            logger.error("plist(byte[])", e);
        }
        return new NSDictionary();
    }

    public static boolean containsPlistNode(NSDictionary dict, String... keys) {
        return extractPlistNode(dict, keys) != null;
    }

    public static Object extractPlistNode(NSDictionary dict, String... keys) {
        NSObject ns = dict;
        for (String key : keys) {
            if (!((NSDictionary) ns).containsKey(key)) {
                return null;
            }
            ns = ((NSDictionary) ns).get(key);
        }

        return ns.toJavaObject();
    }

    public static Object extractMapNode(Map<String, Object> dict, String... keys) {
        Object ns = dict;
        for (String key : keys) {
            if (!((Map<?, ?>) ns).containsKey(key)) {
                return null;
            }
            ns = ((Map<?, ?>) ns).get(key);
        }

        return ns;
    }

    public static NSDictionary plist(Map<String, Object> map) {
        NSDictionary res = new NSDictionary();
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (e.getValue() instanceof Map) {
                res.put(e.getKey(), plist((Map) e.getValue()));
            } else if (e.getValue() instanceof NSObject) {
                res.put(e.getKey(), (NSObject) e.getValue());
            } else {
                res.put(e.getKey(), e.getValue());
            }
        }

        return res;
    }

    public static NSArray arrayAdd(NSArray array, NSObject element) {
        NSObject[] old = array.getArray();
        int length = old.length;
        NSObject[] newArray = new NSObject[old.length + 1];
        System.arraycopy(old, 0, newArray, 0, old.length);
        newArray[length] = element;
        return new NSArray(newArray);
    }

    public static long uidToLong(UID uid) {
        return new BigInteger(1, uid.getBytes()).longValueExact();
    }

    public static String toDisplayString(NSObject value) {
        if (value == null || value instanceof NSNull) {
            return "null";
        }
        if (value instanceof NSDictionary || value instanceof NSArray) {
            return value.toXMLPropertyList();
        }
        return value.toString();
    }
}