package com.xiao.ios.lockdown.lockdownService.instrument.archive;

import com.dd.plist.NSObject;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.NSURL;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.text.ParseException;

public class NSURLTest {

    @Test
    void testURL() throws ParseException {

        String url = "file://hello/text.xt";
        NSURL nsurl = new NSURL(null, "file://hello/text.xt");
        NSObject object = NSKeyedArchiver.archive(nsurl);

        String string = object.toXMLPropertyList();
        System.out.println(string);

        NSObject unarchive = NSKeyedUnarchiver.unarchive(object);
        String afterUnarchive = unarchive.toJavaObject(String.class);
        Assert.assertEquals(afterUnarchive,url);
    }
}
