package com.xiao.ios.lockdown.lockdownService.instrument.archive;

import com.dd.plist.*;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import org.apache.commons.io.FileUtils;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.text.ParseException;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

public class NSKeyedArchiverTest {

    private String allProcessInfoPlistPath;

    @BeforeMethod
    public void setUp() {
        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        allProcessInfoPlistPath = mockResourcesPath + File.separator + "plist" + File.separator + "allprocessinfo.plist";

    }

    private String restult = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
            "<!DOCTYPE plist PUBLIC \"-//Apple//DTD PLIST 1.0//EN\" \"http://www.apple.com/DTDs/PropertyList-1.0.dtd\">\n" +
            "<plist version=\"1.0\">\n" +
            "<dict>\n" +
            "\t<key>$version</key>\n" +
            "\t<integer>100000</integer>\n" +
            "\t<key>$archiver</key>\n" +
            "\t<string>NSKeyedArchiver</string>\n" +
            "\t<key>$objects</key>\n" +
            "\t<array>\n" +
            "\t\t<string>$null</string>\n" +
            "\t\t<dict>\n" +
            "\t\t\t<key>NS.keys</key>\n" +
            "\t\t\t<array>\n" +
            "\t\t\t\t<dict>\n" +
            "\t\t\t\t\t<key>CF$UID</key>\n" +
            "\t\t\t\t\t<integer>2</integer>\n" +
            "\t\t\t\t</dict>\n" +
            "\t\t\t\t<dict>\n" +
            "\t\t\t\t\t<key>CF$UID</key>\n" +
            "\t\t\t\t\t<integer>3</integer>\n" +
            "\t\t\t\t</dict>\n" +
            "\t\t\t</array>\n" +
            "\t\t\t<key>NS.objects</key>\n" +
            "\t\t\t<array>\n" +
            "\t\t\t\t<dict>\n" +
            "\t\t\t\t\t<key>CF$UID</key>\n" +
            "\t\t\t\t\t<integer>4</integer>\n" +
            "\t\t\t\t</dict>\n" +
            "\t\t\t\t<dict>\n" +
            "\t\t\t\t\t<key>CF$UID</key>\n" +
            "\t\t\t\t\t<integer>5</integer>\n" +
            "\t\t\t\t</dict>\n" +
            "\t\t\t</array>\n" +
            "\t\t\t<key>$class</key>\n" +
            "\t\t\t<dict>\n" +
            "\t\t\t\t<key>CF$UID</key>\n" +
            "\t\t\t\t<integer>6</integer>\n" +
            "\t\t\t</dict>\n" +
            "\t\t</dict>\n" +
            "\t\t<string>com.apple.private.DTXBlockCompression</string>\n" +
            "\t\t<string>com.apple.private.DTXConnection</string>\n" +
            "\t\t<integer>2</integer>\n" +
            "\t\t<integer>1</integer>\n" +
            "\t\t<dict>\n" +
            "\t\t\t<key>$classname</key>\n" +
            "\t\t\t<string>NSDictionary</string>\n" +
            "\t\t\t<key>$classes</key>\n" +
            "\t\t\t<array>\n" +
            "\t\t\t\t<string>NSDictionary</string>\n" +
            "\t\t\t\t<string>NSObject</string>\n" +
            "\t\t\t</array>\n" +
            "\t\t</dict>\n" +
            "\t</array>\n" +
            "\t<key>$top</key>\n" +
            "\t<dict>\n" +
            "\t\t<key>root</key>\n" +
            "\t\t<dict>\n" +
            "\t\t\t<key>CF$UID</key>\n" +
            "\t\t\t<integer>1</integer>\n" +
            "\t\t</dict>\n" +
            "\t</dict>\n" +
            "</dict>\n" +
            "</plist>";

    @Test
    public void test_archive() {
        NSDictionary testDic = new NSDictionary();
        testDic.put("com.apple.private.DTXBlockCompression",new NSNumber(2));
        testDic.put("com.apple.private.DTXConnection",new NSNumber(1));

        NSObject after = NSKeyedArchiver.archive(testDic);

        String afterArchive = after.toXMLPropertyList();

        Assert.assertEquals(afterArchive,restult);

    }

    @Test
    public void test_arcive_and_unarchive_NSDictionary() throws ParseException {
        NSDictionary testDic = new NSDictionary();
        String key1 = "com.apple.private.DTXBlockCompression";
        String key2 = "com.apple.private.DTXConnection";

        testDic.put(key1,new NSNumber(2));
        testDic.put(key2,new NSNumber(1));

        NSObject afterArchive = NSKeyedArchiver.archive(testDic);

        NSObject afterUnarchive = NSKeyedUnarchiver.unarchive(afterArchive);

        Assert.assertEquals(afterUnarchive,testDic);

    }

    @Test
    public void test_arcive_and_unarchive_NSArray() throws ParseException {
        String key1 = "com.apple.private.DTXBlockCompression";
        String key2 = "com.apple.private.DTXConnection";

        NSArray array = new NSArray(new NSString(key1), new NSString(key2));

        NSObject afterArchive = NSKeyedArchiver.archive(array);

        NSObject afterUnarchive = NSKeyedUnarchiver.unarchive(afterArchive);

        Assert.assertEquals(afterUnarchive,array);

    }
    @Test
    public void test_unarhive_allprocess() throws Exception {

        byte[] payloadSlice = FileUtils.readFileToByteArray(new File(allProcessInfoPlistPath));
        NSObject archivedPayloadObject = null;
        NSObject payloadObject = null;

        archivedPayloadObject = PropertyListParser.parse(payloadSlice);
        payloadObject = NSKeyedUnarchiver.unarchive(archivedPayloadObject);

        Assert.assertEquals((payloadObject instanceof NSArray),true);
        Assert.assertNotNull(payloadObject);

        Assert.assertEquals(((NSArray)payloadObject).count(),187 );
    }

    @Test
    public void test_arcive_and_unarchive_String() throws ParseException {
        String key1 = "com.apple.private.DTXBlockCompression";
        NSString string1 = new NSString(key1);
        NSObject afterArchive = NSKeyedArchiver.archive(string1);
        NSObject afterUnarchive = NSKeyedUnarchiver.unarchive(afterArchive);
        Assert.assertEquals(afterUnarchive,string1);

    }


    @Test
    public void test_arcive_and_unarchive_NSData() throws Exception {
        String test = "string";
        NSData data1 = new NSData(test);


        NSObject afterArchive1 = NSKeyedArchiver.archive(data1);
        NSObject afterUnarchive1 = NSKeyedUnarchiver.unarchive(afterArchive1);


        byte[] test2 = new byte[100];
        Arrays.fill( test2, (byte) 1 );

        NSObject afterArchive2 = NSKeyedArchiver.archive(test2);
        NSObject afterUnarchive2 = NSKeyedUnarchiver.unarchive(afterArchive2);
        NSData afterData2 = (NSData) afterUnarchive2;

        Assert.assertEquals(afterUnarchive1,data1);
        Assert.assertEquals(afterData2.bytes(),test2);

    }

    @Test
    public void test_nested_arrays_survive_binary_and_xml_archive_roundtrips() throws Exception {
        NSArray nested = new NSArray(new NSString("argument"), new NSNumber(42));
        NSDictionary input = new NSDictionary();
        input.put("arguments", new NSArray(nested, new NSArray()));
        NSDictionary archive = NSKeyedArchiver.archive(input);

        NSObject binary = PropertyListParser.parse(BinaryPropertyListWriter.writeToArray(archive));
        NSObject xml = PropertyListParser.parse(archive.toXMLPropertyList().getBytes(java.nio.charset.StandardCharsets.UTF_8));

        Assert.assertEquals(NSKeyedUnarchiver.unarchive(binary), input);
        Assert.assertEquals(NSKeyedUnarchiver.unarchive(xml), input);
    }

    @Test
    public void test_static_archiver_preserves_growing_object_table_references() throws Exception {
        NSDictionary input = new NSDictionary();
        input.put("arguments", new NSArray(new NSString("one"), new NSString("two")));
        List<NSObject> objects = new ArrayList<>();
        objects.add(new NSString("$null"));
        UID root = NSKeyedArchiver.archive(input, objects);
        NSDictionary top = new NSDictionary();
        top.put("root", root);
        NSDictionary archive = new NSDictionary();
        archive.put("$objects", new NSArray(objects.toArray(NSObject[]::new)));
        archive.put("$top", top);
        archive.put("$version", 100000);
        archive.put("$archiver", "NSKeyedArchiver");

        NSObject binary = PropertyListParser.parse(BinaryPropertyListWriter.writeToArray(archive));
        Assert.assertEquals(NSKeyedUnarchiver.unarchive(binary), input);
    }
}
