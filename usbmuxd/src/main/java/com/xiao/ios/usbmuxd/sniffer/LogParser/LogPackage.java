//package com.xiao.ios.usbmuxd.sniffer.LogParser;
//
//import com.dd.plist.NSDictionary;
//import com.dd.plist.NSObject;
//import com.xiao.ios.archive.NSKeyedUnarchiver;
//
//import java.io.IOException;
//
//public class LogPackage {
//    public long timestamp;
//    public int uid;
//    public int pid;
//    public String cmd;
//    public boolean isSending;
//    public int packageLength;
//    public int socket;
//    public String serviceName; // com.apple.testmanagerd.lockdown
//
//    public String fullData;
//    public NSObject content;
//    public byte[] contentBytes;
//
//    public NSObject lockdownMessage;
//
//    public LogPackage(String fullData) throws IOException {
//        this.fullData = fullData;
//        String[] lines = fullData.split("\n");
//        String[] infos = lines[1].split("\\s+");
//        timestamp = Long.parseLong(infos[0]);
//        cmd = infos[3];
//        isSending = infos[4].equals("W");
//        packageLength = Integer.parseInt(infos[5]);
//        socket = Integer.parseInt(infos[6]);
//        serviceName = infos[7].replace("(", "").replace(")", "");
//
//        String dataString = "";
//        for (int i = 3; i < lines.length; i++) {
//            String currentLine = lines[i];
//
//            if (!currentLine.substring(0, 11).endsWith(":")) {
//                continue;
//            }
//
//            String d = currentLine.substring(12,  Integer.min(12 + 48, currentLine.length())).replaceAll("\\s+", "");
//            dataString += d;
//        }
//
//        contentBytes = hexStringToByteArray(dataString);
//
//        if (packageLength != contentBytes.length) {
//            throw new IOException("length mismatch");
//        }
//
////            if(serviceName.equals("com.apple.testmanagerd.lockdown") ||
////                    serviceName.equals("com.apple.instruments.remoteserver")) {
////                try {
////                    lockdownMessage = PropertyListParser.parse(contentBytes);
////                } catch (PropertyListFormatException e) {
////                    e.printStackTrace();
////                } catch (ParseException e) {
////                    e.printStackTrace();
////                } catch (ParserConfigurationException e) {
////                    e.printStackTrace();
////                } catch (SAXException e) {
////                    e.printStackTrace();
////                }
////            }
//
//    }
//
//    /* s must be an even-length string. */
//    public static byte[] hexStringToByteArray(String s) {
//        int len = s.length();
//        byte[] data = new byte[len / 2];
//        for (int i = 0; i < len; i += 2) {
//            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
//                    + Character.digit(s.charAt(i+1), 16));
//        }
//        return data;
//    }
//
//
//    @Override
//    public String toString() {
//        String rs = "LogPackage{" +
//                "timestamp=" + timestamp +
//                ", uid=" + uid +
//                ", pid=" + pid +
//                ", cmd='" + cmd + '\'' +
//                ", isSending=" + isSending +
//                ", packageLength=" + packageLength +
//                ", socket=" + socket +
//                '}';
//
//        if (lockdownMessage != null) {
//            if(lockdownMessage instanceof NSDictionary && ((NSDictionary) lockdownMessage).containsKey("$version")) {
//                rs += "arhicved plist: \n";
//                rs += lockdownMessage.toXMLPropertyList();
//                rs += "=============";
//                rs += NSKeyedUnarchiver.unarchive(lockdownMessage).toXMLPropertyList();
//            } else {
//                rs += "plain plist: \n";
//                rs += lockdownMessage.toXMLPropertyList();
//            }
//        }
//        return rs;
//    }
//}
