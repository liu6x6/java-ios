package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;


public class NSObjectUtil {

    private static Logger logger = LoggerFactory.getLogger(NSObjectUtil.class);



    public static void compare(NSDictionary a1, NSDictionary a2) {
        NSArray o1 = (NSArray) a1.get("$objects");
        NSArray o2 = (NSArray) a2.get("$objects");

        int l1 = o1.count();
        int l2 = o2.count();
        Assert.assertEquals(l1,l2);

        for (int i = 0; i < l1; i++) {
            NSObject object1 = o1.objectAtIndex(i);
            NSObject object2 = o2.objectAtIndex(i);

            if (!isEqual(object1,object2)) {
                logger.info("objects at index {} are not equal",i);
                logger.info("object1 = {}",object1);
                logger.info("object2 = {}",object2);
            }

        }

    }

    public static boolean isEqual(NSObject a1,NSObject a2) {

        if (a1 instanceof NSDictionary dictionary1) {
            if (a2 instanceof NSDictionary dictionary2) {
                var c1 = dictionary1.count();
                var c2 = dictionary2.count();
                if (c1 ==0 && c2 == 0) {
                    return true;
                }
                if (c2 == c1) {
                    for (String k : dictionary1.keySet()){
                        if (dictionary2.keySet().contains(k)) {
                            NSObject o1 = dictionary1.get(k);
                            NSObject o2 = dictionary2.get(k);
                            return isEqual(o1,o2);
                        }

                    }

                }

            }
            return false;
        }
        else if (a1 instanceof  NSArray aa1) {
            if (a2 instanceof NSArray aa2) {
                var c1 = aa1.count();
                var c2 = aa2.count();
                if (c1 ==0 && c2 == 0) {
                    return true;
                }
                if (c2 == c1) {
                    for (int i = 0; i < c1; i ++) {
                        var v1 = aa1.objectAtIndex(i);
                        if (!aa2.containsObject(v1)) {
                            return false;
                        }
                    }
                    return true;
                }

            }
            return false;
        }
        else if (a1 instanceof NSString) {
            return a1.toString().equalsIgnoreCase(a2.toString());
        }
        else if (a1 instanceof UID uid) {
            if (a2 instanceof  UID uid2) {
                return uid.equals(uid2);
            }
            return false;
        }
        else if (a1 instanceof NSNumber n1) {
            if (a2 instanceof  NSNumber n2) {
                return n1.intValue() == n2.intValue();
            }
            return false;
        }
        else {
            return a1.equals(a2);
        }



    }

}
