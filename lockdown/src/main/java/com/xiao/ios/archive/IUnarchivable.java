package com.xiao.ios.archive;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;

import java.util.Map;

public interface IUnarchivable {

     default NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {
         NSDictionary output = new NSDictionary();
         for (Map.Entry<String, Object> entry : info.entrySet()) {
             if (entry.getKey().equals("$class")) {
                 continue;
             }
             Object value = entry.getValue();
             if (value instanceof NSNumber number){
                 output.put(entry.getKey(), number);
             } else {
                 NSObject oo = unarchiver.parseUIDObject(value);
                 output.put(entry.getKey(), oo);
             }

         }
         return output;
    }
}
