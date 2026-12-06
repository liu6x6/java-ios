package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.NSObject;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.XCTTestIdentifier;
import com.xiao.ios.archive.XCTestCaseRunConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

public class XCTestCaseRunConfigurationTest {

    private static final Logger logger = LoggerFactory.getLogger(XCTestCaseRunConfigurationTest.class);
    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);
        NSKeyedUnarchiver.registerClass(XCTTestIdentifier.class);
        NSKeyedUnarchiver.registerClass(XCTestCaseRunConfiguration.class);

    }


    private String bin1;
    private String empty;

    @BeforeMethod
    public void setUp() {
        String resourceName = "XCTTestIdentifier.bin";
        String empty_binrName = "XCTestCaseRunConfiguration_empty.bin";

        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
        bin1 = mockResourcesPath + File.separator + "XCTCapabilities" + File.separator + resourceName;

        empty =  mockResourcesPath + File.separator + "XCTCapabilities" + File.separator + empty_binrName;

    }


    @Test
    public void test_empty() throws Exception {

        NSObject base = PropertyListParser.parse(empty);


        NSObject unarchive2 =  NSKeyedUnarchiver.unarchive(base);
        logger.info("unarchive2 = {}",unarchive2);

//        NSDictionary after_archive = NSKeyedArchiver.archive(xctCapabilities);


    }
}
