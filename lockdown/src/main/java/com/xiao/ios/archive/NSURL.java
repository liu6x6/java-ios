package com.xiao.ios.archive;

import com.dd.plist.*;
import com.xiao.ios.util.PlistUtils;

import java.util.Map;

public class NSURL extends NSDictionary implements IClassInfo, IPreserializeValues, IDirectSerialization, IUnarchivable {

    private String relative;
    public NSURL(String relative) {
        this(null, relative);
        this.relative = relative;
    }

    public NSURL(String base, String relative) {
        put("NS.base", base);
        put("$class", null);
        put("NS.relative", relative);
        this.relative = relative;
    }

    public String getRelative() {
        return relative;
    }

    public NSURL() {
        this(null, null);
    }

    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {

        if (info.containsKey("NS.base")) {
            int index = 0;
            if (info.get("NS.base") instanceof UID) {
                index = Math.toIntExact(PlistUtils.uidToLong((UID) info.get("NS.base")));
            } else if (info.get("NS.base") instanceof NSNumber) {
                index = ((NSNumber) info.get("NS.base")).intValue();
            } else if (info.get("NS.base") instanceof NSDictionary) {
                NSNumber uid = (NSNumber) ((NSDictionary) info.get("NS.base")).get("CF$UID");
                index = uid.intValue();
            }
            NSString base = (NSString) objects.objectAtIndex(index);
            if (!base.getContent().equals("$null")) {
                put("NS.base", base);
            }
        }
        if (info.containsKey("NS.relative")) {
            int index = 0;
            if (info.get("NS.relative") instanceof UID) {
                index = Math.toIntExact(PlistUtils.uidToLong((UID) info.get("NS.relative")));
            } else if (info.get("NS.relative") instanceof NSNumber) {
                index = ((NSNumber) info.get("NS.relative")).intValue();
            } else if (info.get("NS.relative") instanceof NSDictionary) {
                NSNumber uid = (NSNumber) ((NSDictionary) info.get("NS.relative")).get("CF$UID");
                index = uid.intValue();
            }
            NSString relative = (NSString) objects.objectAtIndex(index);
            if (!relative.getContent().equals("$null")) {
                put("NS.relative", relative);
            }
        }

        String base = null;
        String relative = null;
        String value = null;
        if (containsKey("NS.base") && get("NS.base") != null) {
            base = ((NSString) get("NS.base")).toJavaObject(String.class);
        }
        if (containsKey("NS.relative") && get("NS.relative") != null) {
            relative = ((NSString) get("NS.relative")).toJavaObject(String.class);
        }
        if (base == null && relative == null) {
            return null;
        } else {
            value = "";
            if (base != null) {
                value += base;
            }
            if (relative != null) {
                value += relative;
            }

            if (value.startsWith("file://")) {
                value = value.substring(7);
            }

            return new NSURL(value);
        }
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "NSURL",
                "NSObject"
        };
    }

    @Override
    public String[] getPreserializeValues() {
        return new String[]{"NS.relative"};
    }

}
