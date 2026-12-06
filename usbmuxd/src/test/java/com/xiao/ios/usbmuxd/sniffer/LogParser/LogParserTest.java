//package com.xiao.ios.usbmuxd.sniffer.LogParser;
//
//import com.xiao.ios.deviceservice.instrument.DTXMessageStream;
//import com.xiao.ios.deviceservice.instrument.InstrumentsException;
//import org.testng.annotations.BeforeMethod;
//import org.testng.annotations.Test;
//
//import java.io.*;
//import java.util.List;
//
//public class LogParserTest {
//    LogParser parser = new LogParser();
//    LogStream rawStream;
//    DTXMessageStream dtxStream;
//
//    String targetFolder = System.getProperty("user.home") + File.separator + "Desktop" + File.separator + "DTXDecode";
//    List<LogPackage> packages;
//
//    @BeforeMethod
//    public void setUp() throws IOException {
//        File f = new File("/var/run/usbmuxd");
//        rawStream = new LogStream(f);
////        dtxStream = new DTXMessageStream(rawStream);
//
//        String resourceName = "logfile.txt";
//        String absolutePath ;//= file.getAbsolutePath();
//
//        String resourcesPath = this.getClass().getClassLoader().getResource("./").getPath();
//        File repoSrcFolder = new File(resourcesPath).getParentFile().getParentFile();
//        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
//        absolutePath = mockResourcesPath + File.separator + "parselog" + File.separator + resourceName;
//
//        packages = parser.parse(absolutePath);
//    }
//
//    @Test(enabled = false)
//    void testInstrumentsWriteLogs() throws IOException {
//        FileOutputStream dtxFileSaveStream = null;
//        ByteArrayOutputStream dtxByteStream;
//        String dtxWritePath = targetFolder + File.separator + "dtx_write.bin";
//
//        try {
//            dtxFileSaveStream = new FileOutputStream(new File(dtxWritePath));
//        } catch(IOException ioe) {
//            // Handle exception here
//            ioe.printStackTrace();
//        }
//
//        int count = 0;
//        for (LogPackage p : packages) {
//
//            if (p.serviceName.equals("com.apple.instruments.remoteserver")) {
//                if (p.isSending && count >= 2) {
//                    String s = new String(p.contentBytes, "UTF-8");
//                    dtxFileSaveStream.write(p.contentBytes);
//                }
//                count += 1;
//            }
//        }
//
//        dtxFileSaveStream.close();
//
//        FileInputStream inputStream = new FileInputStream(new File(dtxWritePath));
//        rawStream.setInputStream(inputStream);
//    }
//
//    @Test(enabled = false)
//    void testInstrumentsReadLogs() throws IOException, InstrumentsException {
//        String serviceName = "com.apple.instruments.remoteserver";
//
//        FileOutputStream dtxFileSaveStream = null;
//        ByteArrayOutputStream dtxByteStream;
//        String dtxPath = targetFolder + File.separator + "dtx_read.bin";
//
//        try {
//            dtxFileSaveStream = new FileOutputStream(new File(dtxPath));
//        } catch(IOException ioe) {
//            // Handle exception here
//            ioe.printStackTrace();
//        } finally {
//        }
//
//        int count = 0;
//        for (LogPackage p : packages) {
//
//            if (p.serviceName.equals(serviceName)) {
//                if (!p.isSending && count >= 1) {
//                    String s = new String(p.contentBytes, "UTF-8");
//                    dtxFileSaveStream.write(p.contentBytes);
//                }
//                count += 1;
//            }
//        }
//
//        dtxFileSaveStream.close();
//
//        FileInputStream inputStream = new FileInputStream(new File(dtxPath));
//        rawStream.setInputStream(inputStream);
//
////        while (true) {
////            DTXMessage message = dtxStream.readDTXMessage();
////        }
//    }
//
//    @Test(enabled = false)
//    void testTestManagerdWriteLogs() throws IOException, InstrumentsException {
//        String serviceName = "com.apple.testmanagerd.lockdown";
//        FileOutputStream dtxFileSaveStream = null;
//        ByteArrayOutputStream dtxByteStream;
//        String dtxPath = targetFolder + File.separator + "dtx_write_testmanagerd.bin";
//
//        try {
//            dtxFileSaveStream = new FileOutputStream(new File(dtxPath));
//        } catch(IOException ioe) {
//            // Handle exception here
//            ioe.printStackTrace();
//        } finally {
//        }
//
//        int count = 0;
//        for (LogPackage p : packages) {
//
//            if (p.serviceName.equals(serviceName)) {
//                if (p.isSending && count >= 2) {
//                    String s = new String(p.contentBytes, "UTF-8");
//                    if (s.contains("<string>Connect</string>")) {
//                        continue;
//                    }
//
//                    if (p.contentBytes.length > 7) {
//                        if (p.contentBytes[0] == 64 && p.contentBytes[1] == 2 &&
//                                p.contentBytes[2] == 0 && p.contentBytes[3] == 0 &&
//                                p.contentBytes[4] == 1
//                        ) {
//                            continue;
//                        }
//
//                    }
//
//
//                    dtxFileSaveStream.write(p.contentBytes);
//                }
//                count += 1;
//            }
//        }
//
//        dtxFileSaveStream.close();
//
//        FileInputStream inputStream = new FileInputStream(new File(dtxPath));
//        rawStream.setInputStream(inputStream);
//
////        while (true) {
////            DTXMessage message = dtxStream.readDTXMessage();
////        }
//    }
//
//    @Test(enabled = false)
//    void testTestManagerdReadLogs() throws IOException, InstrumentsException {
//        String serviceName = "com.apple.testmanagerd.lockdown";
//        FileOutputStream dtxFileSaveStream = null;
//        ByteArrayOutputStream dtxByteStream;
//        String dtxPath = targetFolder + File.separator + "dtx_read_testmanagerd.bin";
//
//        try {
//            dtxFileSaveStream = new FileOutputStream(new File(dtxPath));
//        } catch(IOException ioe) {
//            // Handle exception here
//            ioe.printStackTrace();
//        } finally {
//        }
//
//        int count = 0;
//        for (LogPackage p : packages) {
//
//            if (p.serviceName.equals(serviceName)) {
//                if (!p.isSending && count >= 1) {
//                    String s = new String(p.contentBytes, "UTF-8");
//                    if (s.contains("<string>Connect</string>")) {
//                        continue;
//                    }
//                    dtxFileSaveStream.write(p.contentBytes);
//                }
//                count += 1;
//            }
//        }
//
//        dtxFileSaveStream.close();
//
//        FileInputStream inputStream = new FileInputStream(new File(dtxPath));
//        rawStream.setInputStream(inputStream);
//
////        while (true) {
////            DTXMessage message = dtxStream.readDTXMessage();
////        }
//    }
//
//
//    @Test(enabled = false)
//    void testLockdownWriteLogs() throws IOException, InstrumentsException {
//        String serviceName = "";
//        FileOutputStream dtxFileSaveStream = null;
//        ByteArrayOutputStream dtxByteStream;
//        String dtxPath = targetFolder + File.separator + "dtx_write_testmanagerd.bin";
//
//        try {
//            dtxFileSaveStream = new FileOutputStream(new File(dtxPath));
//        } catch(IOException ioe) {
//            // Handle exception here
//            ioe.printStackTrace();
//        } finally {
//        }
//
//        int count = 0;
//        for (LogPackage p : packages) {
//
//            if (p.serviceName == null || p.serviceName.equals(serviceName)) {
//                if (p.isSending) {
//                    String s = new String(p.contentBytes, "UTF-8");
//                    if (s.contains("<string>Connect</string>")) {
//                        continue;
//                    }
//
//                    if (p.contentBytes.length > 7) {
//                        if (p.contentBytes[0] == 64 && p.contentBytes[1] == 2 &&
//                                p.contentBytes[2] == 0 && p.contentBytes[3] == 0 &&
//                                p.contentBytes[4] == 1
//                        ) {
//                            continue;
//                        }
//
//                    }
//
//
//                    dtxFileSaveStream.write(p.contentBytes);
//                }
//                count += 1;
//            }
//        }
//
//        dtxFileSaveStream.close();
//
//        FileInputStream inputStream = new FileInputStream(new File(dtxPath));
//        rawStream.setInputStream(inputStream);
//
////        while (true) {
////            DTXMessage message = dtxStream.readDTXMessage();
////        }
//    }
//}
