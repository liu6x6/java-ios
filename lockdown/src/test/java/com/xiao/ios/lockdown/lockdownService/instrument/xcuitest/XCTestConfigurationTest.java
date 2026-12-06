package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.NSURL;
import com.xiao.ios.archive.NSUUID;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.text.ParseException;
import java.util.HashMap;
import java.util.UUID;


public class XCTestConfigurationTest {

    private static final Logger logger = LoggerFactory.getLogger(XCTestConfigurationTest.class);
    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTestConfiguration17.class);

    }


    private String xctestConfigurationPlist;
    private String xctestConfigurationPlistBin;

    @BeforeMethod
    public void setUp() {
        String resourceName = "XCTestConfiguration_b.plist";
        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        xctestConfigurationPlist = mockResourcesPath + File.separator + "plist" + File.separator + resourceName;

        xctestConfigurationPlistBin =  mockResourcesPath + File.separator + "plist" + File.separator + "XCTestConfiguration.bin";

        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTRuntimeIssueDetectionPolicy.class);
        NSKeyedUnarchiver.registerClass(XCTRepetitionPolicy.class);
        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);

    }

    @Test
    void testXCTestConf18() throws Exception{
        var fileName = "/Users/xiao/Desktop/iOS18_XCTestConfiguration.bin.plist";
        File plist = new File(fileName);

        NSObject base = PropertyListParser.parse(plist);

        logger.info("base = \n{}",base.toXMLPropertyList());

        Assert.assertNotNull(base);


        XCTestConfiguration17 xcTestConfiguration18 = generateXCTestConfiguration18();
        NSObject xcTestConfigurationObject = NSKeyedArchiver.archive(xcTestConfiguration18);
        logger.info("========================  XCTestConfiguration 18+ ======================== ");


        String filePath = "/Users/xiao/Desktop/ios17XCTestConfiguration.plist";
        byte[] configData = BinaryPropertyListWriter.writeToArray(xcTestConfigurationObject);

        FileUtils.writeByteArrayToFile(new File(filePath), configData);

        NSDictionary b1 = (NSDictionary)base;
        NSDictionary c1 = (NSDictionary)xcTestConfigurationObject;
        NSObjectUtil.compare(b1,c1);


        logger.info("========================  workingConf before UnArcthive ======================== ");
        logger.info(xcTestConfigurationObject.toXMLPropertyList());

        NSObject workingConfUnActhive = NSKeyedUnarchiver.unarchive(xcTestConfigurationObject);
        logger.info("========================  workingConf  UnArcthive ======================== ");

        logger.info(workingConfUnActhive.toXMLPropertyList());
        XCTestConfiguration17 aa = (XCTestConfiguration17)workingConfUnActhive;
        logger.info(aa.content.toXMLPropertyList());


    }


    @Test
    void testXCTestConf17() throws IOException, ParserConfigurationException, ParseException, SAXException, PropertyListFormatException {

//        NSKeyedUnarchiver.registerClass(NSSet.class);

        File plist = new File(xctestConfigurationPlistBin);

        NSObject base = PropertyListParser.parse(plist);
        logger.info(base.toXMLPropertyList());

        Assert.assertNotNull(base);

        NSObject workingConfUnActhive = NSKeyedUnarchiver.unarchive(base);

        logger.info("========================  workingConf UnActhive ======================== ");
        logger.info(workingConfUnActhive.toXMLPropertyList());

        // for iOS17
        XCTestConfiguration xcTestConfiguration17 = generateXCTestConfiguration17();
        NSObject xcTestConfigurationObject = NSKeyedArchiver.archive(xcTestConfiguration17);
        logger.info("========================  XCTestConfiguration 17+ ======================== ");

        logger.info(xcTestConfigurationObject.toXMLPropertyList());
        String filePath = "/Users/xiao/Desktop/ios17XCTestConfiguration.plist";
//        workingConfArchive.
        byte[] configData = BinaryPropertyListWriter.writeToArray(xcTestConfigurationObject);

        FileUtils.writeByteArrayToFile(new File(filePath), configData);

//        Assert.assertNotNull(workingConf);
    }


    @Test
    public void test_readFrom_unarchive() throws Exception {
        String binFile = "/Users/xiao/work7/go/go-ios/ios/nskeyedarchiver/fixtures/xctestconfiguration.bin";
        File file = new File(binFile);
        NSObject auxiObject = PropertyListParser.parse(file);

        logger.info(auxiObject.toXMLPropertyList());

        Assert.assertNotNull(auxiObject);

        NSObject workingConfUnActhive = NSKeyedUnarchiver.unarchive(auxiObject);
        XCTestConfiguration17 a = (XCTestConfiguration17) workingConfUnActhive;
        logger.info("workingConfUnActhive = {}",workingConfUnActhive);


    }


    @Test
    void testXCTestConfRead() throws IOException, ParserConfigurationException, ParseException, SAXException, PropertyListFormatException {

        File plist = new File(xctestConfigurationPlist);

        NSObject base = PropertyListParser.parse(plist);
        System.out.println(base.toXMLPropertyList());
        Assert.assertNotNull(base);

        XCTestConfiguration workingConf = generateXCTestConfiguration();
        NSObject workingConfArchive = NSKeyedArchiver.archive(workingConf);
        System.out.println(workingConfArchive.toXMLPropertyList());
        Assert.assertNotNull(workingConf);
    }

    // for <= iOS17
    XCTestConfiguration generateXCTestConfiguration()  {
        String appPathOnDevice = "/var/aaaa";
        String productModuleName = "WebDriverAgentRunner";
        String xctestBundleURL = "file://" + appPathOnDevice + "/PlugIns/" + productModuleName + ".xctest";
        String testBundleId = "com.apple.test.WebDriverAgentRunner-Runner";

        String xconfig_file_name = "WebDriverAgentRunner-01234567-0123-0123-0123-012345678901.xctestconfiguration";
        String deviceFilePath = "tmp/" + xconfig_file_name;

        UUID sessionIdentifier = UUID.randomUUID();
        XCTestConfiguration xcTestConfiguration = new XCTestConfiguration(XCTestConfiguration.VERSION_2, testBundleId, productModuleName, sessionIdentifier, xctestBundleURL);

        return xcTestConfiguration;
    }

    // for iOS17+
    XCTestConfiguration generateXCTestConfiguration17()  {
        String appPathOnDevice = "/private/var/containers/Bundle/Application/AC1802F3-BB71-4237-9580-976BA552A15F/WebDriverAgentRunner-Runner.app";
        String productModuleName = "WebDriverAgentRunner";
        String xctestBundleURL = "file://" + appPathOnDevice + "/PlugIns/" + productModuleName + ".xctest";
        String testBundleId = "com.apple.test.WebDriverAgentRunner-Runner";

//        targetApplicationPath="/private/var/containers/Bundle/Application/AC1802F3-BB71-4237-9580-976BA552A15F/WebDriverAgentRunner-Runner.app"

        UUID sessionIdentifier = UUID.randomUUID();

        String targetApplicationPath = "/private/var/containers/Bundle/Application/AC1802F3-BB71-4237-9580-976BA552A15F/WebDriverAgentRunner-Runner.app";
        String testBundleURL =  "PlugIns/WebDriverAgentRunner.xctest";

        XCTestConfiguration xcTestConfiguration = new XCTestConfiguration(testBundleId, productModuleName, sessionIdentifier, testBundleURL,targetApplicationPath);


        return xcTestConfiguration;
    }

    // for iOS18+
    XCTestConfiguration17 generateXCTestConfiguration18() throws MalformedURLException {

        String appPathOnDevice = "/private/var/containers/Bundle/Application/E41C5CF6-34E0-494A-8B0D-A02CC0CAB51C/WebDriverAgentRunner-Runner.app";
        String productModuleName = "WebDriverAgentRunner";
        String xctestBundleURL = "file://" + appPathOnDevice + "/PlugIns/" + productModuleName + ".xctest";
        String testBundleId = "com.apple.test.WebDriverAgentRunner-Runner";

//        targetApplicationPath="/private/var/containers/Bundle/Application/AC1802F3-BB71-4237-9580-976BA552A15F/WebDriverAgentRunner-Runner.app"

        UUID sessionIdentifier = UUID.randomUUID();

        String targetApplicationPath = appPathOnDevice;
        String testBundleURL =  "PlugIns/WebDriverAgentRunner.xctest";

        XCTestConfiguration17 xcTestConfiguration = new XCTestConfiguration17(testBundleId, productModuleName, sessionIdentifier, testBundleURL,targetApplicationPath);


        return xcTestConfiguration;
    }

    @Test
    void testXCTestArchiveDictionary() throws ParseException {

        XCTestConfiguration workingConf = new XCTestConfiguration();

        NSObject workingConfArchive = NSKeyedArchiver.archive(workingConf);
        System.out.println(workingConfArchive.toXMLPropertyList());

        NSObject workingConfUnActhive = NSKeyedUnarchiver.unarchive(workingConfArchive);
//        System.out.println(workingConfUnActhive);
//        Assert.assertEquals(workingConf,workingConfUnActhive);
        Assert.assertNotNull(workingConfUnActhive);
    }

    @Test
    void testXCTestArchiveDictionary2() throws  ParseException {

        XCTestConfiguration workingConf = generateXCTestConfiguration();

        NSObject workingConfArchive = NSKeyedArchiver.archive(workingConf);
        System.out.println(workingConfArchive.toXMLPropertyList());

        NSObject unarchive = NSKeyedUnarchiver.unarchive(workingConfArchive);
//        System.out.println(unarchive);
        Assert.assertNotNull(unarchive);


    }

    @Test
    void testNSURLWrite() throws URISyntaxException, ParseException {
        NSURL url = new NSURL(null, "file:///private/var/containers/Bundle/Application/11231FE0-975B-4E1F-9CDD-0875A44C62C9/WebDriverAgentRunner-Runner.app/PlugIns/WebDriverAgentRunner.xctest");
        NSObject archive = NSKeyedArchiver.archive(url);

        System.out.println(archive.toXMLPropertyList());
        NSObject unarchive = NSKeyedUnarchiver.unarchive(archive);
        System.out.println(unarchive);
        Assert.assertNotNull(unarchive);

    }

    @Test
    void testNSUUIDWrite() throws ParseException {
        NSUUID url = new NSUUID(UUID.randomUUID());
        NSObject archive = NSKeyedArchiver.archive(url);

        System.out.println(archive.toXMLPropertyList());
        NSObject unarchive = NSKeyedUnarchiver.unarchive(archive);
        System.out.println(unarchive);
        Assert.assertNotNull(unarchive);
    }

    @Test
    void testHashMap()  {
        HashMap<String, Object> map = new HashMap<>();
        map.put("hello", null);
        NSObject archive = NSKeyedArchiver.archive(map);
        System.out.println(archive.toXMLPropertyList());

        Assert.assertNotNull(archive);

    }
}
