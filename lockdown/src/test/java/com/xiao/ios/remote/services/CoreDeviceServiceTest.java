package com.xiao.ios.remote.services;

import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.archive.NSMutableDictionary;
import com.xiao.ios.remote.RemoteXPCConnection;
import com.xiao.ios.util.HexDump;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CoreDeviceServiceTest {

    private static final Logger logger = LoggerFactory.getLogger(CoreDeviceServiceTest.class);
    @BeforeMethod
    public void setup() {
        
    }


    @Test
    public void  test_build_LaunchResult() throws Exception {
       Map request = Map.of(
               "auditToken", List.of(4294967295L,
                501L,
                501L,
                501L,
                501L,
                1584L,
                0L,
                4122L));

        byte[] data = RemoteXPCConnection.beforeSendRequest(request,true,0);

        String hexString = HexDump.hexDump2(data);
        logger.info("xpc wrapper Message = \n{}",hexString);

        String filePath = "/Users/xiao/Desktop/java-launch2.bin";

        FileUtils.writeByteArrayToFile(new File(filePath),data);
    }

    @Test
    public void test_buildRequest_simple() throws Exception {


        Map<String,Object> request = CoreDeviceService.buildRequest1();

        byte[] data = RemoteXPCConnection.beforeSendRequest(request,true,0);


        String hexString = HexDump.hexDump2(data);
        logger.info("xpc wrapper Message = \n{}",hexString);

        String filePath = "/Users/xiao/Desktop/java-launch.bin";

        FileUtils.writeByteArrayToFile(new File(filePath),data);


    }
    
    @Test
    public void test_buildRequest() throws Exception {

        String bundleId =  "com.apple.test.WebDriverAgentRunner-Runner";
        List arguments = List.of();

        byte[] data_uid = new byte[]{
                (byte) 0x1f, (byte) 0xc2, (byte) 0x86,(byte) 0x84, (byte) 0x67, (byte) 0xd9, (byte) 0x4c,(byte) 0xff,(byte) 0x9f,
                (byte) 0x06, (byte) 0x10, (byte) 0xf7, (byte) 0x02, (byte) 0xd9, (byte) 0x5b, (byte) 0x13,
        };
        UUID uuid = buildUUID(data_uid);
        String sessionIdentifier = "792F6A0A-8A28-4523-A810-6E15C89B5D79";


        NSDictionary options = new NSMutableDictionary();
        options.put("ActivateSuspended", new NSNumber(1L)); // false means make it foreground
        options.put("StartSuspendedKey", new NSNumber(0L));
        options.put("__ActivateSuspended",new NSNumber(1L));

        byte[] bytes = BinaryPropertyListWriter.writeToArray(options);

        String libraries = "/Developer/usr/lib/libMainThreadChecker.dylib";
        String testBundlePath = "/private/var/containers/Bundle/Application/3FDA3A90-C236-4322-872E-4F591E1CEDB6/WebDriverAgentRunner-Runner.app/PlugIns/WebDriverAgentRunner.xctest";

        Map environmentVariables =  new HashMap<>();
//                Map.of(
//                "CA_ASSERT_MAIN_THREAD_TRANSACTIONS", "0",
//                "CA_DEBUG_TRANSACTIONS",             "0",
//                "DYLD_INSERT_LIBRARIES",              libraries,
//                "DYLD_FRAMEWORK_PATH",               "/System/Developer/Library/Frameworks",
//                "DYLD_LIBRARY_PATH",                "/System/Developer/usr/lib",
//
//                "MTC_CRASH_ON_REPORT",             "1",
//                "NSUnbufferedIO",                  "YES",
//                "OS_ACTIVITY_DT_MODE",             "YES",
//                "SQLITE_ENABLE_THREAD_ASSERTIONS", "1",
//                "XCTestBundlePath",                 testBundlePath
//
//        );
        environmentVariables.put("CA_ASSERT_MAIN_THREAD_TRANSACTIONS", "0");
        environmentVariables.put( "CA_DEBUG_TRANSACTIONS",             "0");

        environmentVariables.put(        "DYLD_INSERT_LIBRARIES",              libraries);
        environmentVariables.put(        "DYLD_FRAMEWORK_PATH",               "/System/Developer/Library/Frameworks");
        environmentVariables.put(        "DYLD_LIBRARY_PATH",                "/System/Developer/usr/lib");

        environmentVariables.put(       "MTC_CRASH_ON_REPORT",             "1");
        environmentVariables.put(        "NSUnbufferedIO",                  "YES");
        environmentVariables.put(        "OS_ACTIVITY_DT_MODE",             "YES");
        environmentVariables.put("SQLITE_ENABLE_THREAD_ASSERTIONS", "1");
        environmentVariables.put(        "XCTestBundlePath",  testBundlePath);

        environmentVariables.put("XCTestConfigurationFilePath","");
        environmentVariables.put("XCTestManagerVariant","DDI");
        environmentVariables.put("XCTestSessionIdentifier",sessionIdentifier);



        Map<String,Object> inputs = Map.of(
                "applicationSpecifier", Map.of(
                        "bundleIdentifier", Map.of(
                                "_0",bundleId
                        )
                ),
                "options", Map.of(
                        "arguments", arguments,
                        "environmentVariables", environmentVariables,
                        "platformSpecificOptions",bytes,
                        "standardIOUsesPseudoterminals",true,
                        "startStopped",false,
                        "terminateExisting",true,
                        "user", Map.of(
                                "active",true
                        )
//                        "workingDirectory",new XPCNull()
                ),
                "standardIOIdentifiers", Map.of(
                        "standardInput",uuid,
                        "standardOutput",uuid,
                        "standardError",uuid
                )
        );

        String deviceId = "3f9e370f-27cd-4e1e-b0d7-7952fc31afd1";


        Map<String,Object> request = CoreDeviceService.buildRequest(AppServiceService.Feature_Launchapplication,inputs,deviceId,deviceId);

        byte[] data = RemoteXPCConnection.beforeSendRequest(request,true,0);


        String hexString = HexDump.hexDump2(data);
        logger.info("xpc wrapper Message = \n{}",hexString);

        String filePath = "/Users/xiao/Desktop/java-launch.bin";

        FileUtils.writeByteArrayToFile(new File(filePath),data);


    }

    public static UUID buildUUID(byte[] bytes) {
        if (bytes.length != 16) {
            throw new IllegalArgumentException("Byte array must be 16 bytes long.");
        }

        // 将字节数组包装为 ByteBuffer，按大端模式读取
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);

        // 读取前 8 字节作为高 64 位，后 8 字节作为低 64 位
        long mostSigBits = buffer.getLong();
        long leastSigBits = buffer.getLong();

        return new UUID(mostSigBits, leastSigBits);
    }
    
}
