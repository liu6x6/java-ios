package com.xiao.ios.util;

import com.dd.plist.NSArray;
import com.dd.plist.NSString;
import com.dd.plist.NSDictionary;
import com.dd.plist.PropertyListParser;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;

public class PlistUtilsTest {
    @Test
    public void test_arrayAdd() {
        NSString string1 = new NSString("hello");
        NSArray array = new NSArray(string1);

        array =  PlistUtils.arrayAdd(array,string1);
        Assert.assertEquals(array.count(),2);

        array = PlistUtils.arrayAdd(array,new NSString("world"));
        Assert.assertEquals(array.count(),3);
    }

    @Test
    public void rendersNestedDeviceInfoAsPlistInsteadOfObjectIdentity() throws Exception {
        NSDictionary info = new NSDictionary();
        info.put("languages", new String[]{"en", "zh"});

        Assert.assertEquals(PropertyListParser.parse(
                PlistUtils.toDisplayString(info).getBytes(StandardCharsets.UTF_8)), info);
        Assert.assertEquals(PlistUtils.toDisplayString(new NSString("device")), "device");
    }
}
