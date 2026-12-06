//package com.xiao.ios.usbmuxd.server.Fixtures;
//
//import com.dd.plist.NSObject;
//import com.dd.plist.PropertyListFormatException;
//import com.dd.plist.PropertyListParser;
//import com.xiao.ios.util.ByteUtils;
//import org.apache.commons.io.FileUtils;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.xml.sax.SAXException;
//
//import javax.xml.parsers.ParserConfigurationException;
//import java.io.File;
//import java.io.IOException;
//import java.nio.ByteBuffer;
//import java.nio.ByteOrder;
//import java.text.ParseException;
//import java.util.HashMap;
//import java.util.Map;
//
//public class FixturesUtil {
//
//    public enum FixturesType {
//        DEVICE_LIST,
//        DEVICE_LIST2,
//        DEVICE_CONNECT,USBMUX_TO_LOCKDOWN,
//        LOCKDOWN_GET_VALUE_OS_VERSION,
//        LOCKDOWN_GET_VALUE_TIME,
//        LOCKDOWN_QUERY_TYPE,
//        SYSLOG_MESSAGES,
//        SYSLOG_SPLIT_MESSAGE_1,
//        SYSLOG_SPLIT_MESSAGE_2,
//        WEBINSPECTOR_PARTIAL_MESSAGES,
//        WEBINSPECTOR_MESSAGES,
//        INSTALLATION_PROXY_LIST_MESSAGE,
//        INSTALLATION_PROXY_INSTALL_MESSAGE,
//        AFC_SUCCESS_RESPONSE,
//        AFC_LIST_DIR_RESPONSE,
//        AFC_FILE_INFO_RESPONSE,
//    }
//
//    private static final Logger logger = LoggerFactory.getLogger("FakeUsbMuxdServer");
//
//    public static  Map<FixturesType,byte[]> fixtureContents = new HashMap<FixturesType,byte[]>();
//
//    public static String getFixturesPath() {
//        String loaderPath = FixturesUtil.class.getClassLoader().getResource("./").getPath();
//        File repoSrcFolder = new File(loaderPath).getParentFile().getParentFile();
//        String resourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";
//
//        String fixturesPath = resourcesPath + File.separator + "fixtures" + File.separator;
//        return fixturesPath;
//    }
//
//    public static String getFixturesFile(String fixtureName) {
//        return getFixturesPath() + fixtureName;
//    }
//
//    public static byte[] getFixturesData(String name) throws IOException {
//        File file = new File(getFixturesFile(name));
//        return FileUtils.readFileToByteArray(file);
//    }
//
//
//    public static void initFixtures() throws IOException {
//
//        if (fixtureContents.size() > 0 ){
//            return;
//        }
//
//        fixtureContents.put(FixturesType.DEVICE_LIST,getFixturesData("usbmuxlistdevicemessage.bin"));
//
//        fixtureContents.put(FixturesType.DEVICE_LIST2,getFixturesData("usbmuxlistdevicemessage2.bin"));
//
//        fixtureContents.put(FixturesType.DEVICE_CONNECT,getFixturesData("usbmuxconnectmessage.bin"));
//
//        fixtureContents.put(FixturesType.USBMUX_TO_LOCKDOWN,getFixturesData("usbmuxconnectandlockdown.bin"));
//        fixtureContents.put(FixturesType.LOCKDOWN_GET_VALUE_OS_VERSION,getFixturesData("lockdowngetvaluemessage.bin"));
//        fixtureContents.put(FixturesType.LOCKDOWN_GET_VALUE_TIME,getFixturesData("lockdowngettimemessage.bin"));
//        fixtureContents.put(FixturesType.LOCKDOWN_QUERY_TYPE,getFixturesData("lockdownquerytypemessage.bin"));
//        fixtureContents.put(FixturesType.SYSLOG_MESSAGES,getFixturesData("syslogmessages.bin"));
//
//        fixtureContents.put(FixturesType.SYSLOG_SPLIT_MESSAGE_1,getFixturesData("syslogsplitmessages1.bin"));
//        fixtureContents.put(FixturesType.SYSLOG_SPLIT_MESSAGE_2,getFixturesData("syslogsplitmessages2.bin"));
//        fixtureContents.put(FixturesType.WEBINSPECTOR_PARTIAL_MESSAGES,getFixturesData("webinspectorpartialmessages.bin"));
//        fixtureContents.put(FixturesType.WEBINSPECTOR_MESSAGES,getFixturesData("webinspectormessages.bin"));
//
//        fixtureContents.put(FixturesType.INSTALLATION_PROXY_LIST_MESSAGE,getFixturesData("installationproxylistmessage.bin"));
//        fixtureContents.put(FixturesType.INSTALLATION_PROXY_INSTALL_MESSAGE,getFixturesData("installationproxyinstallmessage.bin"));
//        fixtureContents.put(FixturesType.AFC_SUCCESS_RESPONSE,getFixturesData("afcsuccessresponse.bin"));
//        fixtureContents.put(FixturesType.AFC_LIST_DIR_RESPONSE,getFixturesData("afclistdirresponse.bin"));
//        fixtureContents.put(FixturesType.AFC_FILE_INFO_RESPONSE,getFixturesData("afcfileinforesponse.bin"));
//
//    }
//
//
//    public static void main(String[] args) throws IOException, ParserConfigurationException, ParseException, SAXException, PropertyListFormatException {
//
//        String fixtures = getFixturesPath();
//        logger.info(fixtures);
//
//        File f = new File(getFixturesFile("usbmuxlistdevicemessage.bin"));
//        byte[] deviceListP = FileUtils.readFileToByteArray(f);
//
//        byte[] first16 = ByteUtils.subBytes(deviceListP,0,16);
//
//        ByteBuffer buffer = ByteBuffer.wrap(first16);
//        buffer.order(ByteOrder.LITTLE_ENDIAN);
//        int length = buffer.getInt();
//        logger.info("usbMuxd Message size is:{}",length);
//
//        byte[] body = ByteUtils.subBytes(deviceListP,16, deviceListP.length - 16);
//
//
//        NSObject object = PropertyListParser.parse(body);
//        logger.info(object.toXMLPropertyList());
//
//    }
//
//}
