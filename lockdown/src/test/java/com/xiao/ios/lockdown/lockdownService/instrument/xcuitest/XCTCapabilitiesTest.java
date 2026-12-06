package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.util.HexDump;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class XCTCapabilitiesTest {


    private static final Logger logger = LoggerFactory.getLogger(XCTCapabilitiesTest.class);
    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);
    }


    private String XCTCapabilitiesbin;
    private String XCTCapabilitiesbin_empty;

    @BeforeMethod
    public void setUp() {
        String resourceName = "XCTCapabilities.bin";
        String empty_binrName = "empty_XCTCapabilities.bin";

        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        XCTCapabilitiesbin = mockResourcesPath + File.separator + "XCTCapabilities" + File.separator + resourceName;

        XCTCapabilitiesbin_empty =  mockResourcesPath + File.separator + "XCTCapabilities" + File.separator + "empty_XCTCapabilities.bin";

    }


    @Test
    public void test_compare_capability() throws Exception {

        NSObject base = PropertyListParser.parse(XCTCapabilitiesbin);

        NSDictionary dictionary = new NSDictionary();

        dictionary.put("XCTIssue capability", 1L);
        dictionary.put("daemon container sandbox extension", 1L);
        dictionary.put("delayed attachment transfer", 1L);
        dictionary.put("expected failure test capability", 1);
        dictionary.put("request diagnostics for specific devices", 1);
        dictionary.put("skipped test capability", 1);
        dictionary.put("test case run configurations", 1);
        dictionary.put("test iterations", 1);
        dictionary.put("test timeout capability", 1);
        dictionary.put("ubiquitous test identifiers", 1);

        XCTCapabilities xctCapabilities = new XCTCapabilities(dictionary);

        NSDictionary archive1 = xctCapabilities.archive();

//        NSObject unarchive2 =  NSKeyedUnarchiver.unarchive(archive1);
//        logger.info("unarchive2 = {}",unarchive2);

//        NSDictionary after_archive = NSKeyedArchiver.archive(xctCapabilities);

        NSDictionary b1 = (NSDictionary)base;
        NSDictionary c1 = (NSDictionary)archive1;
        NSObjectUtil.compare(b1,c1);
    }

    @Test
    public void test_archive_capabilityg() throws Exception {

        NSObject base = PropertyListParser.parse(XCTCapabilitiesbin);

        NSDictionary dictionary = new NSDictionary();

        dictionary.put("XCTIssue capability",1L);
        dictionary.put("daemon container sandbox extension",1L);
        dictionary.put("delayed attachment transfer",1L);
        dictionary.put("expected failure test capability",1);
        dictionary.put("request diagnostics for specific devices",1);
        dictionary.put("skipped test capability",1);
        dictionary.put("test case run configurations",1);
        dictionary.put("test iterations",1);
        dictionary.put("test timeout capability",1);
        dictionary.put("ubiquitous test identifiers",1);

        XCTCapabilities xctCapabilities = new XCTCapabilities(dictionary);

//        NSDictionary archive1 = xctCapabilities.archive();
//        NSObject unarchive2 =  NSKeyedUnarchiver.unarchive(archive1);
//        logger.info("unarchive2 = {}",unarchive2);

        NSDictionary after_archive = NSKeyedArchiver.archive(xctCapabilities);



        byte[] payloadData = BinaryPropertyListWriter.writeToArray(after_archive);
        String payloadHex = HexDump.hexDump2(payloadData);

//        var temp =  new File("/Users/xiao/Desktop/XCTCapabilities-my.bin");
//        FileUtils.writeByteArrayToFile(temp, payloadData);

        logger.info("after_archive = {}",after_archive);
        logger.info("payloadHex = \n{}",payloadHex);

       NSObject unarchive =  NSKeyedUnarchiver.unarchive(after_archive);

        logger.info("unarchive = {}",unarchive);
    }



    @Test
    public void test_create_empty() throws Exception {
        XCTCapabilities xctCapabilities_empty = new XCTCapabilities();

        NSDictionary archive1 = xctCapabilities_empty.archive();

        NSObject unarchive2 =  NSKeyedUnarchiver.unarchive(archive1);

        logger.info("unarchive2 = {}",unarchive2);



        NSDictionary after_archive = NSKeyedArchiver.archive(xctCapabilities_empty);


        byte[] payloadData = BinaryPropertyListWriter.writeToArray(after_archive);
        String payloadHex = HexDump.hexDump2(payloadData);

        var temp =  new File("/Users/xiao/Desktop/empty_XCTCapabilities-my.bin");
        FileUtils.writeByteArrayToFile(temp, payloadData);

        logger.info("after_archive = {}",after_archive);
        logger.info("payloadHex = \n{}",payloadHex);

        NSObject unarchive =  NSKeyedUnarchiver.unarchive(after_archive);

        logger.info("unarchive = {}",unarchive);



    }

    @Test
    public void test_unarchive_XCTCapabilities() throws Exception {
        File file = new File(XCTCapabilitiesbin);
        byte[] emptyData = Files.readAllBytes(file.toPath());

        NSObject auxiObject;
        try {
            auxiObject = PropertyListParser.parse(file);
        } catch (Exception e) {
            throw new IOException(e);
        }
        NSObject unarchiveObject;
        unarchiveObject = NSKeyedUnarchiver.unarchive(auxiObject);

        logger.info("unarchiveObject = \n{}",unarchiveObject);

    }

    @Test
    public void test_unarchive_empty() throws Exception {
        File file = new File(XCTCapabilitiesbin_empty);
        byte[] emptyData = Files.readAllBytes(file.toPath());

        NSObject auxiObject;
        try {
            auxiObject = PropertyListParser.parse(emptyData);
        } catch (Exception e) {
            throw new IOException(e);
        }
        NSObject unarchiveObject;
        unarchiveObject = NSKeyedUnarchiver.unarchive(auxiObject);

        logger.info("unarchiveObject = \n{}",unarchiveObject);

    }



}
