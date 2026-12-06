package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.dd.plist.*;
import com.xiao.ios.archive.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.math.BigInteger;
import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class XCTestConfiguration extends NSDictionary implements IClassInfo, IPreserializeValues, ISecureCoding, IUnarchivable {

    public static final int VERSION_1 = 1;
    public static final int VERSION_2 = 2;

    private static final String TEST_BUNDLE_URL = "testBundleURL";
    private static final String SESSION_IDENTIFIER = "sessionIdentifier";
    private static final String PRODUCT_MODULE_NAME = "productModuleName";
    private static final String AGGREGATE_STATISTICS_BEFORE_CRASH = "aggregateStatisticsBeforeCrash";
    private static final Logger logger = LoggerFactory.getLogger(XCTestConfiguration.class);

    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
    }

    private int formatVersion = 2;

    public XCTestConfiguration(int formatVersion, String testBundleId, String productModuleName,
                               UUID sessionIdentifier, String testBundleURL) {
        setFormatVersion(formatVersion);

        String automationFrameworkPath = "/Developer/Library/PrivateFrameworks/XCTAutomationSupport.framework"; // 19
        String automationSupportPath = "/System/iOSSupport/System/Library/PrivateFrameworks/XCTAutomationSupport.framework"; //20

        NSMutableDictionary aggregateStatisticsBeforeCrash = new NSMutableDictionary();
        aggregateStatisticsBeforeCrash.put("XCSuiteRecordsKey", new NSMutableDictionary());

        setAggregateStatisticsBeforeCrash(aggregateStatisticsBeforeCrash);

        NSMutableDictionary dependencies = new NSMutableDictionary();
        dependencies.put(testBundleId, "/Users/auser/Library/Developer/Xcode/DerivedData/WebDriverAgent-hbgdjucdfxdeapdvofxwvnbmzqpw/Build/Products/Debug-iphoneos/WebDriverAgentRunner-Runner.app");
        setTestApplicationDependencies(dependencies);
        // if we need to update the product module name?
        setProductModuleName(productModuleName);
        setSessionIdentifier(sessionIdentifier);

        setAutomationFrameworkPath(automationFrameworkPath);
        setBridgedProcessAutomationFrameworkPath(automationSupportPath);
        setBaselineFileRelativePath(null);
        setBaselineFileURL(null);
        setRandomExecutionOrderingSeed(null);
        setTestsToRun(null);
        setTestsToSkip(null);
        setTargetApplicationBundleID(null);
        setTargetApplicationPath(null);
        setTreatMissingBaselinesAsFailures(false);
        setDisablePerformanceMetrics(true);
        setEmitOSLogs(false);
        setGatherLocalizableStringsData(false);
        setInitializeForUITesting(true);
        setReportActivities(false);
        setSystemAttachmentLifetime(2);
        setTestsDrivenByIDE(false);
        setTestExecutionOrdering(0);
        setTestsMustRunOnMainThread(true);
        setTestApplicationUserOverrides(null);
        setTestBundleRelativePath(null);
        setTargetApplicationArguments(List.of());
        setUserAttachmentLifetime(1);
        setReportResultsToIDE(false);
        setTestBundleURL(testBundleURL);
    }


    // for iOS17+
    /*  below keys are required
    "aggregateStatisticsBeforeCrash", "automationFrameworkPath", "productModuleName", "sessionIdentifier",
            "targetApplicationBundleID", "targetApplicationPath", "testBundleURL", "testsToRun", "testsToSkip",
            "testIdentifiersToRun", "testIdentifiersToSkip", "IDECapabilities"]
      */
    public boolean checkPropertys(){
        String[] keys = { "aggregateStatisticsBeforeCrash", "automationFrameworkPath", "productModuleName", "sessionIdentifier",
                "targetApplicationBundleID", "targetApplicationPath", "testBundleURL", "testsToRun", "testsToSkip",
                "testIdentifiersToRun", "testIdentifiersToSkip", "IDECapabilities"};
        for (String k: keys) {
            if (!this.containsKey(k)) {
                logger.error("XCTestConfiguration missed key {}",k);
                return false;
            }
        }

        return true;
    }

    public XCTestConfiguration(String testBundleId, String productModuleName, UUID sessionIdentifier,
                               String testBundleURL, String targetApplicationPath) {

        UID nullId = new UID("null",BigInteger.valueOf(0));
        // for the value null not the number 0
// for iOS17+ we need some new key & value
        put("targetApplicationPath",targetApplicationPath);
        put("baselineFileRelativePath",0);
        setEmitOSLogs(false);
        put("maximumTestExecutionTimeAllowance",0); //UID 0
        setTestBundleURL(testBundleURL); //PlugIns/WebDriverAgentRunner.xctest

        put("defaultTestExecutionTimeAllowance",0);
        put("randomExecutionOrderingSeed",0);
        setTestsDrivenByIDE(false);

        put("baselineFileURL",0);
        setGatherLocalizableStringsData(false);
        setSystemAttachmentLifetime(2);

        put("preferredScreenCaptureFormat",2);

        put("testApplicationUserOverrides",0);

        put("testBundleRelativePath",0);
        setTestsMustRunOnMainThread(true);


        NSMutableDictionary aggregateStatisticsBeforeCrash = new NSMutableDictionary();
        aggregateStatisticsBeforeCrash.put("XCSuiteRecordsKey", new NSMutableDictionary());

        setAggregateStatisticsBeforeCrash(aggregateStatisticsBeforeCrash);
        setSessionIdentifier(sessionIdentifier);
        setTestExecutionOrdering(0);


        NSDictionary dictionary = new NSDictionary();
        dictionary.put("expected failure test capability",true);
        dictionary.put("test case run configurations",true);
        dictionary.put("test timeout capability",  true);
        dictionary.put("test iterations",true);
        dictionary.put("request diagnostics for specific devices", true);
        dictionary.put( "delayed attachment transfer",  true);
        dictionary.put("skipped test capability", true);
        dictionary.put("daemon container sandbox extension",true);
        dictionary.put("ubiquitous test identifiers", true);
        dictionary.put("XCTIssue capability",true);

        XCTCapabilities xctCapabilities = new XCTCapabilities(dictionary);

        put("IDECapabilities",xctCapabilities);
        setTargetApplicationBundleID(testBundleId); // need for iOS17+
        setInitializeForUITesting(true);
        setTreatMissingBaselinesAsFailures(false);
        setProductModuleName(productModuleName);

        String automationFrameworkPath = "/Developer/Library/PrivateFrameworks/XCTAutomationSupport.framework"; // 19

        // if we need to update the product module name?
        setAutomationFrameworkPath(automationFrameworkPath);
        setDisablePerformanceMetrics(false);
        setUserAttachmentLifetime(0);
        setReportActivities(true);
        setReportResultsToIDE(true);

        put("testTimeoutsEnabled",false);

//        String automationSupportPath = "/System/iOSSupport/System/Library/PrivateFrameworks/XCTAutomationSupport.framework"; //20

//        setBridgedProcessAutomationFrameworkPath(automationSupportPath);
//        setTargetApplicationPath(targetApplicationPath);

    }


    public XCTestConfiguration() {
        NSMutableDictionary aggregateStatisticsBeforeCrash = new NSMutableDictionary();
        aggregateStatisticsBeforeCrash.put("XCSuiteRecordsKey", new NSMutableDictionary());
        setAggregateStatisticsBeforeCrash(aggregateStatisticsBeforeCrash);
    }

    public void setFormatVersion(int formatVersion) {
        this.formatVersion = formatVersion;
        put("formatVersion", formatVersion);
    }

    public void setBaselineFileRelativePath(String baselineFileRelativePath) {
        put("baselineFileRelativePath", baselineFileRelativePath);
    }

    public void setRandomExecutionOrderingSeed(String randomExecutionOrderingSeed) {
        put("randomExecutionOrderingSeed", randomExecutionOrderingSeed);
    }

    public void setTestBundleURL(String testBundleURL) {
        put(TEST_BUNDLE_URL, new NSURL(testBundleURL));
    }

    public void setTargetApplicationArguments(Collection<String> targetApplicationArguments) {
        put("targetApplicationArguments", targetApplicationArguments);
    }

    public void setSessionIdentifier(UUID sessionIdentifier) {
        put(SESSION_IDENTIFIER, new NSUUID(sessionIdentifier));
    }

    public void setTestApplicationDependencies(NSMutableDictionary testApplicationDependencies) {
        put("testApplicationDependencies", testApplicationDependencies);
    }

    public void setProductModuleName(String productModuleName) {
        put(PRODUCT_MODULE_NAME, productModuleName);
    }

    public void setAutomationFrameworkPath(String automationFrameworkPath) {
        put("automationFrameworkPath", automationFrameworkPath);
    }

    public void setInitializeForUITesting(Boolean initializeForUITesting) {
        put("initializeForUITesting", initializeForUITesting);
    }

    public void setBridgedProcessAutomationFrameworkPath(String bridgedProcessAutomationFrameworkPath) {
        put("bridgedProcessAutomationFrameworkPath", bridgedProcessAutomationFrameworkPath);
    }

    public void setSystemAttachmentLifetime(int systemAttachmentLifetime) {
        put("systemAttachmentLifetime", new NSNumber(systemAttachmentLifetime));
    }

    public void setEmitOSLogs(boolean emitOSLogs) {
        put("emitOSLogs", emitOSLogs);
    }

    public void setTestsDrivenByIDE(boolean testsDrivenByIDE) {
        put("testsDrivenByIDE", testsDrivenByIDE);
    }

    public void setTestExecutionOrdering(int testExecutionOrdering) {
        put("testExecutionOrdering", new NSNumber(testExecutionOrdering));
    }

    public void setTestsMustRunOnMainThread(boolean testsMustRunOnMainThread) {
        put("testsMustRunOnMainThread", testsMustRunOnMainThread);
    }

    public void setTestsToRun(Collection<String> testsToRun) {
        put("testsToRun", testsToRun);
    }

    public void setTestsToSkip(Collection<String> testsToSkip) {
        put("testsToSkip", testsToSkip);
    }

    public void setTreatMissingBaselinesAsFailures(boolean treatMissingBaselinesAsFailures) {
        put("treatMissingBaselinesAsFailures", treatMissingBaselinesAsFailures);
    }

    public void setTestBundleRelativePath(String testBundleRelativePath) {
        put("testBundleRelativePath", testBundleRelativePath);
    }

    public void setBaselineFileURL(URI baselineFileURL) {
        put("baselineFileURL", baselineFileURL);
    }

    public void setTargetApplicationBundleID(String targetApplicationBundleID) {
        put("targetApplicationBundleID", targetApplicationBundleID);
    }

    public void setTargetApplicationEnvironment(String targetApplicationEnvironment) {
        put("targetApplicationEnvironment", targetApplicationEnvironment);
    }

    public void setTargetApplicationPath(String targetApplicationPath) {
        put("targetApplicationPath", targetApplicationPath);
    }

    public void setTestApplicationUserOverrides(String testApplicationUserOverrides) {
        put("testApplicationUserOverrides", testApplicationUserOverrides);
    }

    public void setGatherLocalizableStringsData(boolean gatherLocalizableStringsData) {
        put("gatherLocalizableStringsData", gatherLocalizableStringsData);
    }

    public void setDisablePerformanceMetrics(boolean disablePerformanceMetrics) {
        put("disablePerformanceMetrics", disablePerformanceMetrics);
    }

    public void setReportResultsToIDE(boolean reportResultsToIDE) {
        put("reportResultsToIDE", reportResultsToIDE);
    }

    public void setReportActivities(boolean reportActivities) {
        put("reportActivities", reportActivities);
    }

    public void setAggregateStatisticsBeforeCrash(NSMutableDictionary aggregateStatisticsBeforeCrash) {
        put(AGGREGATE_STATISTICS_BEFORE_CRASH, aggregateStatisticsBeforeCrash);
    }

    public void setUserAttachmentLifetime(int userAttachmentLifetime) {
        put("userAttachmentLifetime", new NSNumber(userAttachmentLifetime));
    }

    public String[] getClassNames() {
        return new String[]{"XCTestConfiguration", "NSObject"};
    }

    @Override
    public String[] getPreserializeValues() {
        if (this.formatVersion == VERSION_2) {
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

        } else {
            return new String[]{
                    TEST_BUNDLE_URL,
                    SESSION_IDENTIFIER,
                    PRODUCT_MODULE_NAME,
                    AGGREGATE_STATISTICS_BEFORE_CRASH
            };
        }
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
        XCTestConfiguration xcTestConfiguration = new XCTestConfiguration();
        xcTestConfiguration.putAll(output.getHashMap());
        return output;
    }
//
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
