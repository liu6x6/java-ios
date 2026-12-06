package com.xiao.ios.lockdown.lockdownService.instrument.archive;

public class NSKeyedUnarchiverTest {


//    private String xpcErrorDataFile;
//    private String fileName;
//
//    @BeforeMethod
//    public void setUp() {
//        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
//        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
//        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
//        xpcErrorDataFile = mockResourcesPath + File.separator + "plist" + File.separator + "XPCErrorData.plist";
//
//        fileName = "/Users/xiao/Desktop/p2-t.plist";
//    }
//
//
//
//    @Test
//    void testXPCErrorArchive() throws Exception {
//
//        File plist = new File(xpcErrorDataFile);
//
//        NSObject base = PropertyListParser.parse(plist);
//        System.out.println(base.toXMLPropertyList());
//        Assert.assertNotNull(base);
//
//        NSObject workingConfUnActhive = NSKeyedUnarchiver.unarchive(base);
//
//        System.out.println("========================");
//
//        System.out.println(workingConfUnActhive.toXMLPropertyList());
//
//        /*
//            <?xml version="1.0" encoding="UTF-8"?>
//<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
//<plist version="1.0">
//<dict>
//	<key>NSCode</key>
//	<integer>5</integer>
//	<key>NSDomain</key>
//	<string>IXRemoteErrorDomain</string>
//	<key>NSUserInfo</key>
//	<dict>
//		<key>NSLocalizedDescription</key>
//		<string>Cancel orphaned coordinator</string>
//		<key>FunctionName</key>
//		<string>+[IXSRemoteInstaller _coordinatorForEmbeddedAppWithRemoteInstallConfiguration:error:]</string>
//		<key>SourceFileLine</key>
//		<integer>96</integer>
//		<key>NSLocalizedFailureReason</key>
//		<string>Unhandled error domain IXRemoteErrorDomain, code 5</string>
//	</dict>
//</dict>
//</plist>
//         */
//
//    }
//
//    @Test
//    void test_readPlist() throws Exception {
//
//        File file = new File(fileName);
//        byte[]  origin = Files.readAllBytes(file.toPath());
//
//        var length = origin.length;
//
//        for (int i = length -1; i >20; i--) {
//            // copy temp byte
//            byte[] temp = new byte[i];
//            System.arraycopy(origin,0,temp,0,i);
//
//
//            try {
//                NSObject base = PropertyListParser.parse(temp);
//                System.out.println("------------------ successed parsed: " + i);
//                System.out.println(base.toXMLPropertyList());
//
//            } catch (Exception e) {
//
//                System.err.println("index = " + i + ":" + e);
//            }
//
//
//
//        }
//
////        NSObject base = PropertyListParser.parse(plist);
////        System.out.println(base.toXMLPropertyList());
////        Assert.assertNotNull(base);
//
//    }



}
