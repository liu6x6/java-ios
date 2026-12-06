package com.xiao.ios.lockdown.lockdownService.instrument.message;

import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestConfiguration;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.util.UUID;

public class DTXMessageTest {

    private static final Logger logger = LoggerFactory.getLogger(DTXMessageTest.class);


    // we need a empty Dtx Message
    @Test
    public void testCreateEmptyDtXMessage() throws Exception {
        DTXMessage dtxMessage = DTXMessage.createEmptyDtxMessage();

        byte[] bytes = dtxMessage.toBytes();
        String hexString = HexDump.hexDump2(bytes);

        logger.info("Hex = \n{}",hexString);

    }

    // we need a empty Dtx Message
    @Test
    public void testCreateEmptyDtXMessage1() throws Exception {
        int conversationIndex = 3;
        conversationIndex ++;
        DTXMessage dtxMessage = DTXMessage.createEmptyDtxMessage();

        DTXMessageHeader header = DTXMessageHeader.createEmpty();
        header.expectsReply = 0;
        header.identifier = 5;
        header.conversationIndex = conversationIndex;
        dtxMessage.rawMessageHeader = header;

        logger.info("dtx = \n{}",dtxMessage);

        byte[] bytes = dtxMessage.toBytes();
        String hexString = HexDump.hexDump2(bytes);

        logger.info("Hex = \n{}",hexString);

    }

    @Test
    public void test_createConfigurationDTXMessage() throws Exception {

        XCTestConfiguration configuration = generateXCTestConfiguration17();

        DTXMessage dtxMessage = new DTXMessage(configuration);

        byte[] bytes = dtxMessage.toBytes();

        logger.info("dtx = \n{}",dtxMessage);
        String hexString = HexDump.hexDump2(bytes);

        logger.info("Hex = \n{}",hexString);

    }

    // for iOS17+
    public XCTestConfiguration generateXCTestConfiguration17()  {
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
}
