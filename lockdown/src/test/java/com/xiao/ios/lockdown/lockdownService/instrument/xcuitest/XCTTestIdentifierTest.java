package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.NSObject;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.XCTTestIdentifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class XCTTestIdentifierTest {


    private static final Logger logger = LoggerFactory.getLogger(XCTTestIdentifierTest.class);
    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);
        NSKeyedUnarchiver.registerClass(XCTTestIdentifier.class);

    }


    private String bin1;
    private String XCTCapabilitiesbin_empty;

    @BeforeMethod
    public void setUp() {
        String resourceName = "XCTTestIdentifier.bin";
        String empty_binrName = "empty_XCTCapabilities.bin";

        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        bin1 = mockResourcesPath + File.separator + "XCTCapabilities" + File.separator + resourceName;

        XCTCapabilitiesbin_empty =  mockResourcesPath + File.separator + "XCTCapabilities" + File.separator + "empty_XCTCapabilities.bin";

    }


    @Test
    public void test_1() throws Exception {

        NSObject base = PropertyListParser.parse(bin1);


        NSObject unarchive2 =  NSKeyedUnarchiver.unarchive(base);
        logger.info("unarchive2 = {}",unarchive2);

//        NSDictionary after_archive = NSKeyedArchiver.archive(xctCapabilities);


    }
}
