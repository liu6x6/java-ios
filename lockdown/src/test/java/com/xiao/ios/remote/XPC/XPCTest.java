package com.xiao.ios.remote.XPC;

import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.archive.NSMutableDictionary;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.file.Files;

public class XPCTest {

    private static final Logger logger = LoggerFactory.getLogger(XPCTest.class);


    @Test
    public void test_read_launch_result() throws Exception {
        var go_file = "/Users/xiao/Desktop/14.bin";
        var java_file = "/Users/xiao/Desktop/java-launch.bin";

        var fileG = new File(go_file);
        var fileJ = new File(java_file);

        byte[] dataG = Files.readAllBytes(fileG.toPath());
//        byte[] dataJ = Files.readAllBytes(fileJ.toPath());
//
//        Assert.assertEquals(dataG,dataJ);
        XPCWrapper objectG = XPCWrapper.from(dataG);
//        XPCWrapper objectJ = XPCWrapper.from(dataJ);


        logger.info(objectG.toString());
        logger.info("=========================");
//        logger.info(objectJ.toString());

    }

    @Test
    public void test_compare_bytes() throws Exception {
        var go_file = "/Users/xiao/Desktop/go-launch.bin";
        var java_file = "/Users/xiao/Desktop/java-launch.bin";

        var fileG = new File(go_file);
        var fileJ = new File(java_file);

        byte[] dataG = Files.readAllBytes(fileG.toPath());
        byte[] dataJ = Files.readAllBytes(fileJ.toPath());

        Assert.assertEquals(dataG,dataJ);
        XPCWrapper objectG = XPCWrapper.from(dataG);
        XPCWrapper objectJ = XPCWrapper.from(dataJ);


        logger.info(objectG.toString());
        logger.info("=========================");
        logger.info(objectJ.toString());

    }

    @Test
    public void test_launchWDA_XPCMessage_simple() throws Exception {
        var fileName = "/Users/xiao/packets/utun7-go1/13.bin";
        fileName = "/Users/xiao/packets/utun5-go/13.bin";
        fileName = "/Users/xiao/Desktop/go-launch.bin";
//        fileName = "/Users/xiao/Desktop/java-launch.bin";

        var file = new File(fileName);

        byte[] data = Files.readAllBytes(file.toPath());

        XPCWrapper object = XPCWrapper.from(data);

        logger.info(object.toString());
    }

    @Test
    public void test_launchWDA_XPCMessage() throws Exception {
        var fileName = "/Users/xiao/packets/utun7-go1/13.bin";
        fileName = "/Users/xiao/packets/utun5-go/13.bin";
        fileName = "/Users/xiao/Desktop/go-launch.bin";
        fileName = "/Users/xiao/Desktop/java-launch.bin";

        var file = new File(fileName);

        byte[] data = Files.readAllBytes(file.toPath());

        XPCWrapper object = XPCWrapper.from(data);

        logger.info(object.toString());

        XPCDictionary payload =  object.payload;
        XPCDictionary input = (XPCDictionary)payload.value().get("CoreDevice.input");
        XPCDictionary options = (XPCDictionary)input.value().get("options");

        XPCData platformSpecificOptions = (XPCData)options.value().get("platformSpecificOptions");

        byte[] pOptions = platformSpecificOptions.value();
        String string = HexDump.hexDump2(pOptions);
        logger.info("platformSpecificOptions = \n{}",string);



        NSDictionary options2 = new NSMutableDictionary();
        options2.put("ActivateSuspended", new NSNumber(1L)); // false means make it foreground
        options2.put("StartSuspendedKey", new NSNumber(0L));
        options2.put("__ActivateSuspended",new NSNumber(1L));


        byte[] bytes = BinaryPropertyListWriter.writeToArray(options2);
        String string2 = HexDump.hexDump2(bytes);
        logger.info("platformSpecificOptions 2 = \n{}",string2);

    }
}
