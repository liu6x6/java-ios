package com.xiao.ios.archive;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;

import java.util.HashMap;
import java.util.Map;


public class DTSysmonTapMessage extends HashMap<String, Object> implements IClassInfo, IDirectSerialization, IUnarchivable {

    public DTSysmonTapMessage() { // Utility
    }

    @Override
    public String[] getClassNames() {
        return new String[]{
                "DTSysmonTapMessage",
                "DTTapMessage",
                "NSObject"
        };
    }

    @Override
    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {
        NSDictionary output = new NSDictionary();

        for (String key : info.keySet()) {
            if (key.equals("$class")) {
                continue;
            }

            Object value = info.get(key);// "DTTapMessagePlist"
            NSObject oo = unarchiver.parseUIDObject(value);
            output.put(key, oo);
        }
        return output;
    }
}

/*
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
	<key>$version</key>
	<integer>100000</integer>
	<key>$archiver</key>
	<string>NSKeyedArchiver</string>
	<key>$top</key>
	<dict>
		<key>root</key>
		<dict>
			<key>CF$UID</key>
			<integer>1</integer>
		</dict>
	</dict>
	<key>$objects</key>
	<array>
		<string>$null</string>
		<dict>
			<key>DTTapMessagePlist</key>
			<dict>
				<key>CF$UID</key>
				<integer>2</integer>
			</dict>
			<key>$class</key>
			<dict>
				<key>CF$UID</key>
				<integer>6</integer>
			</dict>
		</dict>
		<dict>
			<key>NS.keys</key>
			<array>
				<dict>
					<key>CF$UID</key>
					<integer>3</integer>
				</dict>
			</array>
			<key>NS.objects</key>
			<array>
				<dict>
					<key>CF$UID</key>
					<integer>4</integer>
				</dict>
			</array>
			<key>$class</key>
			<dict>
				<key>CF$UID</key>
				<integer>5</integer>
			</dict>
		</dict>
		<string>k</string>
		<integer>1024</integer>
		<dict>
			<key>$classname</key>
			<string>NSMutableDictionary</string>
			<key>$classes</key>
			<array>
				<string>NSMutableDictionary</string>
				<string>NSDictionary</string>
				<string>NSObject</string>
			</array>
		</dict>
		<dict>
			<key>$classname</key>
			<string>DTSysmonTapMessage</string>
			<key>$classes</key>
			<array>
				<string>DTSysmonTapMessage</string>
				<string>DTTapMessage</string>
				<string>NSObject</string>
			</array>
		</dict>
	</array>
</dict>
</plist>
 */
