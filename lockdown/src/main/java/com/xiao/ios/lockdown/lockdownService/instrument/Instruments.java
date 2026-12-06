package com.xiao.ios.lockdown.lockdownService.instrument;

public final class Instruments {
    private Instruments() {}
    public static final String SERVICE_NAME = "com.apple.instruments.remoteserver";
    public static final String SERVICE_NAME_IOS_14 = SERVICE_NAME + ".DVTSecureSocketProxy";
    public static final String RSD_SERVICE_NAME = "com.apple.instruments.dtservicehub";
    public static final String testmanagerdiOS17 = "com.apple.dt.testmanagerd.remote";

    public static String getServiceName(String productVersion) {
        if (productVersion.compareTo("14.0") >= 0) {
            return SERVICE_NAME_IOS_14;
        }
        return SERVICE_NAME;
    }

    public static final class CAPABILITIES {
        private CAPABILITIES() {}
        public static final String WATCH_PROCESS_CONTROL = "com.apple.dt.Xcode.WatchProcessControl";
        public static final String RESOURCE_CONTROL = "com.apple.xcode.resource-control";
        public static final String UI_AUTOMATION = "com.apple.instruments.UIAutomation";
        public static final String DTX_BLOCK_COMPRESSION = "com.apple.private.DTXBlockCompression";
        public static final String DTX_CONNECTION = "com.apple.private.DTXConnection";

    }

    public static final class SERVICE {
        private SERVICE() {}
        public static final String PROCESS_CONTROL = "com.apple.instruments.server.services.processcontrol";
        /*
         _selector
            - stopObservingPid:
            - launchSuspendedProcessWithDevicePath:bundleIdentifier:environment:arguments:options:
            - sendSignal:toPid:
            - startObservingPid:
            - suspendPid:
            - resumePid:
            - killPid:
            - sendProcessControlEvent:toPid:
         */

        public static final String DEVICE_INFO = "com.apple.instruments.server.services.deviceinfo";
        /*
        _selector
            - machTimeInfo
            - runningProcesses
            - nameForGID:
            - execnameForPid:
            - isRunningPid:
            - machKernelName
            - symbolicatorSignatureForPid: trackingSelector:
            - unregisterSignatureTrackingForPid:
            - enableExpiredPidTracking:
            - symbolicatorSignaturesForExpiredPids
            - directoryListingForPath:
            - iconDescriptionFileForAppPath:
            - hardwareInformation
            - traceCodesFile
            - kpepDatabase
            - sysmonProcessAttributes
            - sysmonSystemAttributes
            - sysmonCoalitionAttributes
            - systemInformation
            - networkInformation
            - nameForUID:
         */
        public static final String ACTIVITY_TRACE_TAP = "com.apple.instruments.server.services.activitytracetap";
        public static final String SYS_MON_TAP = "com.apple.instruments.server.services.sysmontap";
        /*
         _selector
            - setConfig
            - fetchDataNow
            - pause
            - stop
            - start
            - unpause
         */
        public static final String NETWORKING = "com.apple.instruments.server.services.networking";
        /*
         _selector
            - replayLastRecordedSession
            - stopMonitoring
            - setTargetPID:
            - startMonitoring
         */

        // get apps status
        public static final String MOBILE_NOTIFICATIONS = "com.apple.instruments.server.services.mobilenotifications";
        /*
        _selector
            - setApplicationStateNotificationsEnabled:
            - setMemoryNotificationsEnabled:
         */
        // get FPS
        public static final String GRAPHICS_OPENGL = "com.apple.instruments.server.services.graphics.opengl";
        /*
        _selector
            - startSamplingAtTimeInterval:processIdentifier:
            - startSamplingAtTimeInterval:
            - availableStatistics
            - driverNames
            - valueForSwitch:
            - setValue: forSwitchName:
            - setSamplingRate:
            - stopSampling
            - cleanup
         */

        // 获取应用数据
        public static final String APPLICATION_LISTING = "com.apple.instruments.server.services.device.applictionListing";
        /*
        _selector
            - installedApplicationsMatching: registerUpdateToken:
            - unregisterUpdateToken:
         */

        // 获取单进程网络数据
        public static final String XCODE_NETWORK_STATISTICS = "com.apple.xcode.debug-gauge-data-providers.NetworkStatistics";
        // 获取内核数据
        public static final String CORE_PROFILE_SESSION_TAP = "com.apple.instruments.server.services.coreprofilesessiontap";
       /*
       _selector
        - fetchDataNow
        - pause
        - stop
        - start
        - unpause
        - setConfig:
        */

        // 获取画面
        public static final String SCREENSHOT = "com.apple.instruments.server.services.screenshot" ;
        /*
         _selector
            - takeScreenshot
        */

        // 控制手机，比如网络，手机状态
        public static final String CONDITION_INDUCER = "com.apple.instruments.server.services.ConditionInducer";
        /*
         _selector
             - availableConditionInducers
             - disableActiveCondition
             - disableConditionWithIdentifier:
             - enableConditionWithIdentifier: profileIdentifier:
         */

        public static final String XCODE_ENERGY = "com.apple.xcode.debug-gauge-data-providers.Energy";
        /*
         _selector
            -stopSamplingForPIDs_:
            -startSamplingForPIDs_:
            -sampleAttributes_forPIDs_:
         */
        public static final String GPU = "com.apple.instruments.server.services.gpu";
        public static final String LOCATION_SIMULATION = "com.apple.instruments.server.services.LocationSimulation";
    }
}
