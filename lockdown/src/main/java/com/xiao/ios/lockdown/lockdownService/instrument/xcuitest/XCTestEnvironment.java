package com.xiao.ios.lockdown.lockdownService.instrument.xcuitest;

import com.xiao.ios.archive.NSMutableDictionary;

public class XCTestEnvironment extends NSMutableDictionary {
    private String CA_ASSERT_MAIN_THREAD_TRANSACTIONS;  // "0"
    private String CA_DEBUG_TRANSACTIONS;               // "0"
    private String NSUnbufferedIO;                      // "YES"
    private String XCTestConfigurationFilePath;
    private String DYLD_FRAMEWORK_PATH;
    private String DYLD_LIBRARY_PATH;

    public XCTestEnvironment(String appPath, String testConfigurationFilePath) {
        this.setCA_ASSERT_MAIN_THREAD_TRANSACTIONS("0");
        this.setCA_DEBUG_TRANSACTIONS("0");
        this.setNSUnbufferedIO("YES");
        this.setXCTestConfigurationFilePath(testConfigurationFilePath);
        this.setDYLD_FRAMEWORK_PATH(appPath + "/Frameworks");
        this.setDYLD_LIBRARY_PATH("/usr/lib/swift:" + appPath + "/Frameworks");
    }

    public void setCA_ASSERT_MAIN_THREAD_TRANSACTIONS(String CA_ASSERT_MAIN_THREAD_TRANSACTIONS) {
        this.CA_ASSERT_MAIN_THREAD_TRANSACTIONS = CA_ASSERT_MAIN_THREAD_TRANSACTIONS;
        this.put("CA_ASSERT_MAIN_THREAD_TRANSACTIONS", CA_ASSERT_MAIN_THREAD_TRANSACTIONS);
    }

    public void setCA_DEBUG_TRANSACTIONS(String CA_DEBUG_TRANSACTIONS) {
        this.CA_DEBUG_TRANSACTIONS = CA_DEBUG_TRANSACTIONS;
        this.put("CA_DEBUG_TRANSACTIONS", CA_DEBUG_TRANSACTIONS);
    }

    public void setNSUnbufferedIO(String NSUnbufferedIO) {
        this.NSUnbufferedIO = NSUnbufferedIO;
        this.put("NSUnbufferedIO", NSUnbufferedIO);
    }

    public void setXCTestConfigurationFilePath(String XCTestConfigurationFilePath) {
        this.XCTestConfigurationFilePath = XCTestConfigurationFilePath;
        this.put("XCTestConfigurationFilePath", XCTestConfigurationFilePath);
    }

    public void setDYLD_FRAMEWORK_PATH(String DYLD_FRAMEWORK_PATH) {
        this.DYLD_FRAMEWORK_PATH = DYLD_FRAMEWORK_PATH;
        this.put("DYLD_FRAMEWORK_PATH", DYLD_FRAMEWORK_PATH);
    }

    public void setDYLD_LIBRARY_PATH(String DYLD_LIBRARY_PATH) {
        this.DYLD_LIBRARY_PATH = DYLD_LIBRARY_PATH;
        this.put("DYLD_LIBRARY_PATH", DYLD_LIBRARY_PATH);
    }
}
