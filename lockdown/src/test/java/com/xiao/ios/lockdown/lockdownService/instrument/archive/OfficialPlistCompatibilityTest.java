package com.xiao.ios.lockdown.lockdownService.instrument.archive;

import com.dd.plist.*;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.NSUUID;
import com.xiao.ios.archive.NSURL;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTCapabilities;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestConfiguration17;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class OfficialPlistCompatibilityTest {
    @DataProvider
    public Object[][] setClassNames() {
        return new Object[][]{{"NSSet"}, {"NSMutableSet"}};
    }

    @Test(dataProvider = "setClassNames")
    public void unarchivesFoundationSetsWithoutForkClasses(String className) throws Exception {
        NSDictionary value = new NSDictionary();
        value.put("NS.objects", new NSArray(uid(3)));
        NSDictionary archive = keyedArchive(value, className, new NSString("member"));

        Assert.assertEquals(decode(archive), new NSArray(new NSString("member")));
    }

    @Test
    public void unarchivesMutableDataWithOfficialNSData() throws Exception {
        byte[] bytes = {0, 1, (byte) 0xff};
        NSDictionary value = new NSDictionary();
        value.put("NS.data", new NSData(bytes));

        Assert.assertEquals(decode(keyedArchive(value, "NSMutableData")), new NSData(bytes));
    }

    @Test
    public void unarchivesFoundationNullAsJavaNull() throws Exception {
        Assert.assertNull(decode(keyedArchive(new NSDictionary(), "NSNull")));
    }

    @Test
    public void resolvesUnsignedUidWithHighBitSet() throws Exception {
        NSObject[] objects = new NSObject[129];
        Arrays.fill(objects, new NSString("unused"));
        objects[0] = new NSString("$null");
        objects[128] = new NSString("large-reference");
        NSDictionary top = new NSDictionary();
        top.put("root", new UID("root", new byte[]{(byte) 0x80}));
        NSDictionary archive = new NSDictionary();
        archive.put("$objects", new NSArray(objects));
        archive.put("$top", top);

        Assert.assertEquals(decode(archive), new NSString("large-reference"));
    }

    @Test
    public void capabilitiesAppendToThePublishedOfficialArray() throws Exception {
        NSDictionary values = new NSDictionary();
        values.put("test timeout capability", true);
        XCTCapabilities capabilities = new XCTCapabilities(values);
        NSDictionary archive = capabilities.archive();

        XCTCapabilities decoded = (XCTCapabilities) decode(archive);
        Assert.assertEquals(decoded.getCapabilitiesDictionry(), capabilities.getCapabilitiesDictionry());
    }

    @Test
    public void archivesModernTestConfigurationWithStableReferences() throws Exception {
        UUID session = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef");
        XCTestConfiguration17 config = new XCTestConfiguration17(
                "test.runner", "Runner", session, "PlugIns/Runner.xctest", "/Applications/Runner.app");

        XCTestConfiguration17 decoded = (XCTestConfiguration17) decode(config.archive());

        Assert.assertEquals(decoded.content.get("productModuleName"), new NSString("Runner"));
        Assert.assertEquals(((NSUUID) decoded.content.get("sessionIdentifier")).getUuidBytes(), NSUUID.getBytesFromUUID(session));
        Assert.assertEquals(((NSURL) decoded.content.get("testBundleURL")).getRelative(), "PlugIns/Runner.xctest");
        Assert.assertTrue(decoded.content.get("IDECapabilities") instanceof XCTCapabilities);
    }

    private static UID uid(int index) {
        return new UID("", BigInteger.valueOf(index));
    }

    private static NSDictionary keyedArchive(NSDictionary value, String className, NSObject... extra) {
        value.put("$class", uid(2));
        NSObject[] objects = new NSObject[3 + extra.length];
        objects[0] = new NSString("$null");
        objects[1] = value;
        objects[2] = NSKeyedArchiver.buildClassDict(List.of(className, "NSObject"));
        System.arraycopy(extra, 0, objects, 3, extra.length);
        NSDictionary top = new NSDictionary();
        top.put("root", uid(1));
        NSDictionary archive = new NSDictionary();
        archive.put("$objects", new NSArray(objects));
        archive.put("$top", top);
        return archive;
    }

    private static NSObject decode(NSDictionary archive) throws Exception {
        return NSKeyedUnarchiver.unarchive(
                PropertyListParser.parse(BinaryPropertyListWriter.writeToArray(archive)));
    }
}
