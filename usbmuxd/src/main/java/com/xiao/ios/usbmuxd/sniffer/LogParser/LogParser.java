//package com.xiao.ios.usbmuxd.sniffer.LogParser;
//
//import com.xiao.ios.archive.NSURL;
//import com.xiao.ios.archive.NSUUID;
//import com.xiao.ios.deviceservice.instrument.dtxMessage.*;
//import com.xiao.ios.deviceservice.instrument.xcuitest.XCTestConfiguration;
//import com.xiao.ios.archive.NSKeyedUnarchiver;
//
//import java.io.BufferedReader;
//import java.io.FileReader;
//import java.io.IOException;
//import java.util.ArrayList;
//import java.util.List;
//
//public class LogParser {
//    static {
//        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
//        NSKeyedUnarchiver.registerClass(NSUUID.class);
//        NSKeyedUnarchiver.registerClass(NSURL.class);
//        NSKeyedUnarchiver.registerClass(DTTapHeartbeatMessage.class);
//        NSKeyedUnarchiver.registerClass(DTTapMessage.class);
//        NSKeyedUnarchiver.registerClass(DTActivityTraceTapMessage.class);
//        NSKeyedUnarchiver.registerClass(DTTapStatusMessage.class);
//        NSKeyedUnarchiver.registerClass(XCActivityRecord.class);
//    }
//
//    public LogParser() { // Utility
//    }
//
//    public List<LogPackage> parse(String filePath) throws IOException {
//        String strCurrentLine;
//
//        StringBuilder aPackage = new StringBuilder();
//        List<LogPackage> packages = new ArrayList<>();
//
//        try (BufferedReader objReader = new BufferedReader(new FileReader(filePath))) {
//            while ((strCurrentLine = objReader.readLine()) != null) {
//                if (strCurrentLine.startsWith("TIMESTAMP")) {
//                    if (!aPackage.isEmpty()) {
//                        LogPackage logPackageObject = new LogPackage(aPackage.toString());
//                        packages.add(logPackageObject);
//                    }
//                    aPackage = new StringBuilder();
//                }
//                aPackage.append(strCurrentLine);
//                aPackage.append("\n");
//            }
//        }
//        return packages;
//    }
//}
