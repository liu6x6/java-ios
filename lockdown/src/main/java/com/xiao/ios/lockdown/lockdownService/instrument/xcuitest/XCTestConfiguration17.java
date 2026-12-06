package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import com.xiao.ios.archive.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.math.BigInteger;
import java.net.MalformedURLException;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

public class XCTestConfiguration17 extends NSDictionary implements IClassInfo, IPreserializeValues, ISecureCoding, IUnarchivable, IArchiverSelf {


    public NSDictionary content;

    private static final String TEST_BUNDLE_URL = "testBundleURL";
    private static final String SESSION_IDENTIFIER = "sessionIdentifier";
    private static final String PRODUCT_MODULE_NAME = "productModuleName";
    private static final String AGGREGATE_STATISTICS_BEFORE_CRASH = "aggregateStatisticsBeforeCrash";
    private static final Logger logger = LoggerFactory.getLogger(XCTestConfiguration17.class);

    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTestConfiguration17.class);
    }

    public XCTestConfiguration17() {

        content = new NSDictionary();

    }

    // for iOS17+
    public boolean checkPropertys(){
        String[] keys = { "aggregateStatisticsBeforeCrash", "automationFrameworkPath", "productModuleName", "sessionIdentifier",
                "targetApplicationBundleID", "targetApplicationPath", "testBundleURL", "testsToRun", "testsToSkip",
                "testIdentifiersToRun", "testIdentifiersToSkip", "IDECapabilities"};
        for (String k: keys) {
            if (!this.content.containsKey(k)) {
                logger.error("XCTestConfiguration missed key {}",k);
                return false;
            }
        }

        return true;
    }

    public XCTestConfiguration17(String testBundleId, String productModuleName, UUID sessionIdentifier,
                               String testBundleURL, String targetApplicationPath) throws MalformedURLException {

        content = new NSDictionary();

        UID nullId = new UID("null",BigInteger.valueOf(0));
        // for the value null not the number 0

// for iOS17+ we need some new key & value
        content.put("targetApplicationPath",targetApplicationPath);
        content.put("baselineFileRelativePath",nullId);

        content.put("emitOSLogs", false);
        content.put("maximumTestExecutionTimeAllowance",nullId); //UID 0
//        new URL(testBundleURL);
        content.put(TEST_BUNDLE_URL, new NSURL(testBundleURL));
//        setTestBundleURL(testBundleURL); //PlugIns/WebDriverAgentRunner.xctest

        content.put("defaultTestExecutionTimeAllowance",nullId);
        content.put("randomExecutionOrderingSeed",nullId);
        content.put("testsDrivenByIDE", false);


        content.put("baselineFileURL",nullId);
        content.put("gatherLocalizableStringsData", false);

        content.put("systemAttachmentLifetime", new NSNumber(2));

        content.put("preferredScreenCaptureFormat",2);

        content.put("testApplicationUserOverrides",nullId);

        content.put("testBundleRelativePath",nullId);

        content.put("testsMustRunOnMainThread", true);


        NSDictionary aggregateStatisticsBeforeCrash = new NSDictionary();
        aggregateStatisticsBeforeCrash.put("XCSuiteRecordsKey", new NSDictionary());

        content.put(AGGREGATE_STATISTICS_BEFORE_CRASH, aggregateStatisticsBeforeCrash);

        content.put(SESSION_IDENTIFIER, new NSUUID(sessionIdentifier));

        content.put("testExecutionOrdering", new NSNumber(0));


        NSDictionary dictionary = new NSDictionary();
        dictionary.put("expected failure test capability",new NSNumber(true));
        dictionary.put("test case run configurations",new NSNumber(true));
        dictionary.put("test timeout capability",  new NSNumber(true));
        dictionary.put("test iterations",new NSNumber(true));
        dictionary.put("request diagnostics for specific devices", new NSNumber(true));
        dictionary.put( "delayed attachment transfer",  new NSNumber(true));
        dictionary.put("skipped test capability", new NSNumber(true));
        dictionary.put("daemon container sandbox extension",new NSNumber(true));
        dictionary.put("ubiquitous test identifiers", new NSNumber(true));
        dictionary.put("XCTIssue capability",new NSNumber(true));

        XCTCapabilities xctCapabilities = new XCTCapabilities(dictionary);

        content.put("IDECapabilities",xctCapabilities);

        content.put("targetApplicationBundleID", testBundleId);

        content.put("initializeForUITesting", true);

        content.put("treatMissingBaselinesAsFailures", false);

        content.put(PRODUCT_MODULE_NAME, productModuleName);

        String automationFrameworkPath = "/System/Developer/Library/PrivateFrameworks/XCTAutomationSupport.framework"; // 19

        // if we need to update the product module name?
        content.put("automationFrameworkPath", automationFrameworkPath);

        content.put("disablePerformanceMetrics", false);
        content.put("userAttachmentLifetime", 0);
        content.put("reportActivities", true);
        content.put("reportResultsToIDE", true);

        content.put("testTimeoutsEnabled",false);

    }


    public XCTestConfiguration17(NSDictionary content) {
        super();
        this.content = content;
    }



    public String[] getClassNames() {
        return new String[]{"XCTestConfiguration", "NSObject"};
    }

    @Override
    public String[] getPreserializeValues() {

            return new String[]{
                    "formatVersion",
                    TEST_BUNDLE_URL,
                    "targetApplicationArguments",
                    SESSION_IDENTIFIER,
                    "testApplicationDependencies",
                    PRODUCT_MODULE_NAME,
                    AGGREGATE_STATISTICS_BEFORE_CRASH,
                    "automationFrameworkPath"
            };
    }

    // need archive it
    public NSDictionary archive() {
        List<NSObject> objects = new ArrayList<>();
        objects.add(new NSString("$null"));

        UID xcconfigRef = new UID("root",BigInteger.valueOf(objects.size()));
        objects.add(this.content);

        UID classRef = new UID("class",BigInteger.valueOf(objects.size()));

//        NSDictionary className = new NSDictionary();
//        className.put("$classes",new NSArray(
//                new NSString("XCTestConfiguration"),
//                new NSString("NSObject")
//        ));
//        className.put("$classname","XCTestConfiguration");
        NSDictionary className = NSKeyedArchiver.buildClassDict(List.of("XCTestConfiguration","NSObject"));

        objects.add(className);

        this.content.put("$class",classRef);
        UID zero = new UID("zero",BigInteger.valueOf(0));

        String[] keys = new String[]{"aggregateStatisticsBeforeCrash", "automationFrameworkPath", "productModuleName", "sessionIdentifier",
                "targetApplicationBundleID", "targetApplicationPath", "testBundleURL", "testsToRun", "testsToSkip",
                "testIdentifiersToRun", "testIdentifiersToSkip", "IDECapabilities"};
        for (String k : keys) {
            if (this.content.containsKey(k)) {
                if (content.get(k).equals(zero)) {
                    logger.info("value is UID 0, skip");
                    continue;
                }
                var value = content.get(k);
               UID ref = NSKeyedArchiver.archive(value,objects);
               content.put(k,ref);
            }
        }


        // create top
        NSDictionary top = new NSDictionary();
//        NSDictionary root = new NSDictionary();
//        root.put("CF$UID",xcconfigRef);
        top.put("root",xcconfigRef);
        // create version

        NSDictionary output = new NSDictionary();
        output.put("$archiver",new NSString("NSKeyedArchiver"));
        output.put("$objects",new NSArray(objects.toArray(NSObject[]::new)));
        output.put("$top",top);
        output.put("$version",new NSNumber(100000));

        return output;
    }

    @Override
    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {
        NSDictionary output = new NSDictionary();
        for (Map.Entry<String, Object> entry : info.entrySet()) {
            if (entry.getKey().equals("$class")) {
                continue;
            }
            Object value = entry.getValue();
            NSObject oo = unarchiver.parseObject(value);
            output.put(entry.getKey(), oo);
        }
        NSDictionary nsDictionary = new NSDictionary();
        nsDictionary.putAll(output.getHashMap());
        XCTestConfiguration17 xcTestConfiguration17 = new XCTestConfiguration17(output);

        return xcTestConfiguration17;
    }

//    public NSDictionary archive() {
//        NSDictionary output = NSKeyedArchiver.archive(this.capabilities_dictionry);
//
//        NSArray objects = (NSArray) output.get("$objects");
//        NSDictionary top = (NSDictionary)output.get("$top");
//
//        UID rootUID =  (UID) top.get("root");
//
//        NSDictionary object = new NSDictionary();
//        object.put("capabilities-dictionary",rootUID);
//
//        int capsReference = objects.size();
//        objects.add(object);
//
//
//        int classref = capsReference + 1;
//        UID id_class = new UID("class", BigInteger.valueOf(classref));
//        object.put("$class",id_class);
//
//        NSDictionary className = new NSDictionary();
//        className.put("$classes",new NSArray(
//                new NSString("XCTCapabilities"),
//                new NSString("NSObject")
//        ));
//        className.put("$classname","XCTCapabilities");
//
//        objects.add(className);
//
//        UID new_rootID = new UID("root",BigInteger.valueOf(capsReference));
//        top.put("root",new_rootID);
//
//        return output;
//    }

}
