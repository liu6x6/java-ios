package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSObject;
import com.dd.plist.NSString;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.NSUUID;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.XCTestManagerIDEInterfaceChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessageHeader;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTCapabilities;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestConfiguration;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.util.HexDump;
import org.apache.commons.io.FilenameUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class DTXMessageStreamTest {

    static {
        NSKeyedUnarchiver.registerClass(XCTestConfiguration.class);
        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);

    }


    private final Logger logger = LoggerFactory.getLogger("DTXMessageStreamTest");
    private  DTXMessageStream dtxMessageStream;
    private String messageBin;
    static private  String dexMessageBinResourcePath;
    private FakeStream stream;

    // this class only for test

    @BeforeMethod
    public void setup() throws Exception {
        String resourceName = "5356_outbound.bin";
        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        dexMessageBinResourcePath = mockResourcesPath + File.separator + "dtxMessage" + File.separator;
        messageBin =  dexMessageBinResourcePath + resourceName;

        stream = new FakeStream(messageBin);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        NSKeyedUnarchiver.registerClass(XCTCapabilities.class);
        NSKeyedUnarchiver.registerClass(NSUUID.class);
    }

    @AfterMethod
    public void teirdown() throws Exception {
        stream.reset();
    }

    static private String getFileNameByNum(String num,Boolean in) {

        var directionS = "inbound";
        if (!in) {
            directionS = "outbound";
        }

        var f1 = dexMessageBinResourcePath + num +"_" + directionS + ".bin";
        return f1;
    }

    static private String getFileNameBase(String baseFolder,String num) {
        var f1 = baseFolder + File.separator +num;
        return f1;
    }

    @Test
    public void test_startExecutingTestPlanWithProtocolVersion() throws Exception {
        XCTestManagerIDEInterfaceChannel xcTestManagerIDEInterfaceChannel = new XCTestManagerIDEInterfaceChannel(dtxMessageStream,1);

        xcTestManagerIDEInterfaceChannel.startExecutingTestPlanWithProtocolVersion(36);

        byte[] msgData = stream.getWrittenMessage();
        String msgHex = HexDump.hexDump2(msgData);

        DTXMessage message = DTXMessage.fromBytes(msgData);
        logger.info("msgHex = \n{}",msgHex);

        logger.info("written message is \n {}",message);
    }

    @Test
    public void test_sendEmptyDtXMessage1() throws Exception {
        int conversationIndex = 3;
        conversationIndex ++;
        DTXMessage emptyDtxMessage = DTXMessage.createEmptyDtxMessage();

        DTXMessageHeader header = DTXMessageHeader.createEmpty();
        header.expectsReply = 0;
        header.identifier = 5;
        header.conversationIndex = conversationIndex;
        emptyDtxMessage.rawMessageHeader = header;

        dtxMessageStream.sendDTXMessage(emptyDtxMessage);

//        logger.info("dtx = \n{}",emptyDtxMessage);

        byte[] bytes = emptyDtxMessage.toBytes();
        String hexString = HexDump.hexDump2(bytes);

        logger.info("Hex = \n{}",hexString);

    }

    @Test
    public void test_requestChannel() throws Exception {
        ControlChannel controlChannel = new ControlChannel(dtxMessageStream,0);

        controlChannel.requestChannel(
                XCTestManagerIDEInterfaceChannel.class,
                XCTestManagerIDEInterfaceChannel.SERVICE_NAME,
                XCTestManagerIDEInterfaceChannel.CHANNEL_CODE);

        byte[] msgData = stream.getWrittenMessage();
        String msgHex = HexDump.hexDump2(msgData);

        DTXMessage message = DTXMessage.fromBytes(msgData);
        logger.info("msgHex = \n{}",msgHex);

        logger.info("written message is \n {}",message);
    }

    @Test
    public void test_initiateControlSessionWithCapabilities() throws Exception {
        XCTestManagerIDEInterfaceChannel xcTestManagerIDEInterfaceChannel = new XCTestManagerIDEInterfaceChannel(dtxMessageStream,1);

        xcTestManagerIDEInterfaceChannel.initiateControlSessionWithCapabilities(new XCTCapabilities());

        byte[] msgData = stream.getWrittenMessage();
        String msgHex = HexDump.hexDump2(msgData);

        DTXMessage message = DTXMessage.fromBytes(msgData);
        logger.info("msgHex = \n{}",msgHex);

        logger.info("written message is \n {}",message);
    }

    @Test
    public void test_parse_dtxMessage_XCTCapabilities() throws Exception {
        String fileName = dexMessageBinResourcePath + File.separator + "0043_inbound-empty_XCTCapabilities.bin";

        File f = new File(fileName);
        byte[] data =  Files.readAllBytes(f.toPath());
//        DTXMessage message1 = DTXMessage.fromBytes(data);
        stream = new FakeStream(fileName);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        DTXMessage message1 = dtxMessageStream.readDTXMessage();

        byte[] messageData = message1.toBytes();
        String messageHex = HexDump.hexDump2(messageData);

        logger.info("messageHex = {}",messageHex);

    }

    @Test
    public void test_parse_dtxMessage_with_empty_XCTCapabilities() throws Exception {
        String fileName = dexMessageBinResourcePath + File.separator + "0068_outbound_empty_ XCTCapabilities.bin";

        File f = new File(fileName);
        byte[] data =  Files.readAllBytes(f.toPath());
//        DTXMessage message1 = DTXMessage.fromBytes(data);
        stream = new FakeStream(fileName);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        DTXMessage message1 = dtxMessageStream.readDTXMessage();

        byte[] messageData = message1.toBytes();
        String messageHex = HexDump.hexDump2(messageData);

        logger.info("messageHex = {}",messageHex);

    }

    @Test
    public void test_readDTXMessageFromOneFile() throws Exception {

       DTXMessage message =  dtxMessageStream.readDTXMessage();
       logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3 message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }

    @Test
    public void test_readDTXMessageFromn3Files_iOS18_XCTestConfiguration() throws Exception {

        var f53 = dexMessageBinResourcePath + "0086_outbound.bin";
        var f56 = dexMessageBinResourcePath + "0087_outbound.bin";
        var f87 = dexMessageBinResourcePath + "0088_outbound.bin";
        var files = new String[]{f53, f56,f87};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);


        DTXMessage message =  dtxMessageStream.readDTXMessage();
        NSObject payloadObject = message.payloadObject;
        NSObject obj = NSKeyedUnarchiver.unarchive(payloadObject);
        logger.info(message.toString());
        Assert.assertNotNull(message);
//
//        logger.info("read the 2 message ========================>");
//        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
//        logger.info(message1.toString());
//
//        logger.info("read the 3 message ========================>");
//        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
//        logger.info(message3.toString());
    }

    @Test
    public void test_readDTXMessageFromn3Files_iOS17_XCTestConfiguration() throws Exception {

        var f53 = dexMessageBinResourcePath + "0053_outbound.bin";
        var f56 = dexMessageBinResourcePath + "0056_outbound.bin";
        var files = new String[]{f53, f56};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);



        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3 message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }

    @Test
    public void test_readDTXMessageFromn2Files() throws Exception {

        var f53 = dexMessageBinResourcePath + "0053_outbound.bin";
        var f56 = dexMessageBinResourcePath + "0056_outbound.bin";
        var files = new String[]{f53, f56};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);



        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3 message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }

    @Test
    public void test_readDTXMessageFromn2Files_message2() throws Exception {

        var f53 = dexMessageBinResourcePath + "0128_outbound.bin";
        var f56 = dexMessageBinResourcePath + "0129_outbound.bin";
        var files = new String[]{f53, f56};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);



        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

         byte[] left =  stream.getInputStream().readAllBytes();

         logger.info("left.size = {}",left.length);
        // how to know what left in the stream

//        logger.info("read the 3 message ========================>");
//        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
//        logger.info(message3.toString());
    }


    @Test
    public void test_readDTXMessageFromn2Files_166_167() throws Exception {
        // this is first message after launch application
        var f1 = dexMessageBinResourcePath + "0166_outbound.bin";
        var f2 = dexMessageBinResourcePath + "0167_outbound.bin";
        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);


        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3 message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }


    @Test
    public void test_readDTXMessageFromn2Files_168_169() throws Exception {
        // this is the message returned from the first message
        var f1 = dexMessageBinResourcePath + "0168_inbound.bin";
        var f2 = dexMessageBinResourcePath + "0169_inbound.bin";
        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);


        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3rd message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }

    @Test
    public void test_readDTXMessageFromFiles_171_172() throws Exception {
        var f1 = dexMessageBinResourcePath + "0171_outbound.bin";
        var f2 = dexMessageBinResourcePath + "0172_outbound.bin";
        var files = new String[]{f1, f2};
        readDTXMessage(files);
    }

    @Test
    public void test_readDTXMessageFromFiles_173_174() throws Exception {
        var f1 = dexMessageBinResourcePath + "0173_inbound.bin";
        var f2 = dexMessageBinResourcePath + "0174_inbound.bin";
        readDTXMessage(new String[]{f1, f2});
    }


    @Test(enabled = false)
    public void test_readDTXMessageFromFiles_175_176() throws Exception {
        var f1 = dexMessageBinResourcePath + "0175_outbound.bin";
        var f2 = dexMessageBinResourcePath + "0176_outbound.bin";
        readDTXMessage(new String[]{f1, f2});
    }

    @Test
    public void test_readDTXMessageFromFiles_178_180() throws Exception {
        var f1 = dexMessageBinResourcePath + "0178_inbound.bin";
        var f2 = dexMessageBinResourcePath + "0180_inbound.bin";
        var files = new String[]{f1, f2};
        readDTXMessage(files);
    }

    public void readDTXMessage(String... files) throws IOException, InstrumentsException {
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);
        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());
    }

    @Test
    public void test_readDTXMessageFromn2Files_181_182() throws Exception {
        // received only one message
        var f1 = dexMessageBinResourcePath + "0181_inbound.bin";
        var f2 = dexMessageBinResourcePath + "0182_inbound.bin";
        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        NSString string = new NSString("1123412jshdkaljdljakd");
        byte[] payloadData = BinaryPropertyListWriter.writeToArray(string);
        logger.info("payloadData = {}", HexDump.hexDump2(payloadData));

        try{
            DTXMessage message =  dtxMessageStream.readDTXMessage();
            logger.info(message.toString());
        } catch (Exception e) {
            logger.error("could not parse the first one");
        }


        logger.info("read the 2nd message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());
    }


    // start from 184 185 back to dt.testmanagerd.remote_60688
    // 3 dtxMessage
    @Test
    public void test_readDTXMessageFromn2Files_184_185() throws Exception {
        // received only one message
        var f1 = dexMessageBinResourcePath + "0184_inbound.bin";
        var f2 = dexMessageBinResourcePath + "0185_inbound.bin";
        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        try{
            DTXMessage message =  dtxMessageStream.readDTXMessage();
            logger.info(message.toString());
        } catch (Exception e) {
            logger.error("could not parse the first one");
        }


        logger.info("read the 2nd message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3rd message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }


    @Test
    public void test_readDTXMessageFromn2Files_186_187() throws Exception {
        // this is the 3rd message
        // only have 2 dtx message
        boolean in = false;

//        var f1 = dexMessageBinResourcePath + "0175_" + direction + ".bin";
//        var f2 = dexMessageBinResourcePath + "0176_outbound.bin";
        var f1 = getFileNameByNum("0186",in);
        var f2 = getFileNameByNum("0187",in);

        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);


        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3rd message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }


    @Test
    public void test_readDTXMessageFromn2Files_188_190() throws Exception {
        // this is the 3rd message
        // only 1 dtx message
        // on another testmanager
        boolean in = false;

        var f1 = getFileNameByNum("0188",in);
        var f2 = getFileNameByNum("0190",in);

        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

//        logger.info("read the 2 message ========================>");
//        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
//        logger.info(message1.toString());
    }


    @Test
    public void test_readDTXMessageFromn2Files_189_191() throws Exception {
        // this is the 3rd message
        // only 3 dtx message
        // on another testmanager
        boolean in = false;

        var f1 = getFileNameByNum("0189",in);
        var f2 = getFileNameByNum("0190",in);

        var files = new String[]{f1, f2};
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        DTXMessage message =  dtxMessageStream.readDTXMessage();
        logger.info(message.toString());

        logger.info("read the 2 message ========================>");
        DTXMessage message1 =  dtxMessageStream.readDTXMessage();
        logger.info(message1.toString());

        logger.info("read the 3rd message ========================>");
        DTXMessage message3 =  dtxMessageStream.readDTXMessage();
        logger.info(message3.toString());
    }

    @Test(enabled = false)
    public void test_readDTXMessageFromn2Files_test() throws Exception {

        var base = "/Users/xiao/Desktop/turn/12-10/003/utun7";
        var b1 = "/Users/xiao/Desktop/turn/12-10/003/utun7/dt.testmanagerd.remote_60668";

        var b2 = base + File.separator + "instruments.dtservicehub_60673";
        var b3 = base + File.separator +"dt.testmanagerd.remote_60667";

        var working = b3;

        ArrayList<String> list = getFilesForFolder(working);
        list.sort(String.CASE_INSENSITIVE_ORDER);
        // how to read every 2 files?
        String first = null;

        for (var f : list) {
            var fullName = working + File.separator + f;
//            logger.info("read file {}",fullName);
            File file = new File(fullName);
            byte[]  origin = Files.readAllBytes(file.toPath());
            var length = origin.length;

            if (length < 32) {
                logger.info("file {} content < 32 should be drop",f);
            } else if (length == 32) {
                if (isDtxMessageHeader(origin)){
                    first = f;
                } else {
                    logger.info("file {} content == 32,but not header, should be drop",f);
                }
            } else {
                if (first != null) {
                    if (isDtxMessageHeader(origin)) {
                        // sigle file
//                        logger.info("0 read only one file {}",first);
//                        logger.info("1 read only one file {}",f);
                        read_Files(new String[]{first},working);
                        read_Files(new String[]{f},working);

                    } else {
//                        logger.info("read 2 files ({}.{})",first,f);
                        read_Files(new String[]{first,f},working);
                    }
                }
                if (isDtxMessageHeader(origin)) {
//                    logger.info("2 read only one file {}",f);
                    read_Files(new String[]{f},working);
                }

                first = null;
            }
        }
    }

    private boolean isDtxMessageHeader(byte[] buffer) throws IOException {
        byte b0 = buffer[0];
        byte b1 = buffer[1];
        byte b2 = buffer[2];
        byte b3 = buffer[3];
        if (b0 == 0x79 && b1 == 0x5b && b2 == 0x3d && b3 == 0x1f) {
            return true;
        }

        return false; // All bytes in the file are zero
    }

    private boolean isAllZeroByteArray(byte[] buffer) throws IOException {

        for (int i = 0; i < buffer.length; i++) {
            if (buffer[i] != 0) {
                return false; // Found a non-zero byte
            }
        }

        return true; // All bytes in the file are zero
    }

    private ArrayList<String> getFilesForFolder(final String folderName) {
        var list= new ArrayList<String>();
        var folder = new File(folderName);
        for (final File fileEntry : folder.listFiles()) {
             var fileName = fileEntry.getName();
             if (FilenameUtils.getExtension(fileName).equalsIgnoreCase("bin")) {
                 list.add(FilenameUtils.getName(fileName));
             }
        }
        return list;
    }


    private void read_Files(String[] f,String base) throws Exception {
        logger.debug("will read file {} at folder {} ",f,base);
        boolean in = true;
        if (f[0].contains("outbound")) {
            in = false;
        }
        var readSend = "";
        if (in) {
            readSend = " <<============== receive";
        } else  {
            readSend = " ===============>> send";
        }
        var fileName = "";

        List<String> fullList = new ArrayList<>();
        for (var a : f) {
            var f1 = getFileNameBase(base,a);
            fullList.add(f1);
            var shortName = FilenameUtils.removeExtension(a);
            fileName += (shortName + " ");
        }

        stream.reset();
        stream.addFiles(fullList);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        var a = stream.available();
        var count = 0;
        logger.info("Parse DTXMessage [{}] {}",fileName,readSend);
        while (a > 0) {
            count ++;
            logger.info("parse message:{} ",count);
            try {
                DTXMessage message =  dtxMessageStream.readDTXMessage();
                logger.info(message.toString());
            } catch (Exception e) {
                logger.error("failed to parse Dtx Message e = {} at {}",e,fileName);
            }

            a = stream.available();

        }

    }

    private void read_Files(String[] f) throws Exception {
        boolean in = false;
        List<String> fullList = new ArrayList<>();
        for (var a : f) {
            var f1 = getFileNameByNum(a,in);
            fullList.add(f1);
        }

        var files = (String[]) fullList.toArray();
        stream.reset();
        stream.addFiles(files);
        var lockdownStream = new LockdownStream(stream);
        dtxMessageStream = new DTXMessageStream(lockdownStream);

        var a = stream.available();
        var count = 0;
        while (a > 0) {
            count ++;
            logger.info("read message {}",count);
            DTXMessage message =  dtxMessageStream.readDTXMessage();
            logger.info(message.toString());
            a = stream.available();

        }

//        Path p1 = FileSystems.getDefault().getPath(f1);
//        p1.getFileName().toString();

//        var name1 = FilenameUtils.getName(f1);
//        var n1 = FilenameUtils.removeExtension(name1);
//
//        Path p2 = FileSystems.getDefault().getPath(f2);
//        var name2 = p2.getFileName().toString();
//        var n2 = FilenameUtils.removeExtension(name2);
//
//
//        logger.error("There are {} dexMessages in {} and {}",count,n1,n2);
    }

    //  read faster
    // 1 how many dtx message

}
