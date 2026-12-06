package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.*;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.lockdown.lockdownService.instrument.message.*;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.util.HexDump;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.text.ParseException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class DTXMessageStream implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(DTXMessageStream.class);
    private final Lock lock = new ReentrantLock();
    private int messageIndex = 1;
    private final Stream rawStream;
    private final LockdownStream lockdownStream;

    private boolean isRunning = false;


    public DTXMessageStream(LockdownStream lockdownStream) {
        this.lockdownStream = lockdownStream;
        this.rawStream = lockdownStream.getRawStream();
        isRunning = true;
    }

    public Stream getRawStream() {
        return rawStream;
    }

    public void invokeNoReplyMethod(String selector, List<Object> arguments, int channel) throws IOException, InstrumentsException {
        invokeMethod(selector, arguments, channel, false);
    }


    public DTXMessage invokeMethod(String selector, List<Object> arguments, int channel) throws IOException, InstrumentsException {
        return invokeMethod(selector, arguments, channel, true);
    }

    public DTXMessage invokeMethod(String selector, List<Object> arguments, int channel, boolean expectReply) throws IOException, InstrumentsException {
        lock.lock();
        messageIndex += 1;
        DTXMessage message = new DTXMessage(selector, arguments);
        message.rawMessageHeader.channelCode = channel;
        message.rawMessageHeader.identifier = messageIndex;
        message.rawMessageHeader.expectsReply = expectReply ? 1 : 0;
        sendDTXMessage(message);
        logger.debug("send message on channel:{}, selector:{}, identifier:{}, conversationIndex:{}, arguments:{}, expectsReply:{}", channel, selector, messageIndex, message.rawMessageHeader.conversationIndex, arguments, expectReply);
        lock.unlock();
        return expectReply ? readDTXMessage(messageIndex) : null;
    }

    public DTXMessage invokeMethod(String selector, List<Object> arguments, int channel, boolean expectReply,int identify) throws IOException, InstrumentsException {
        lock.lock();
        DTXMessage message = new DTXMessage(selector, arguments);
        message.rawMessageHeader.channelCode = channel;
        message.rawMessageHeader.identifier = identify;
        message.rawMessageHeader.expectsReply = expectReply ? 1 : 0;
        sendDTXMessage(message);
        logger.debug("send message on channel:{}, selector:{}, identifier:{}, conversationIndex:{}, arguments:{}, expectsReply:{}", channel, selector, messageIndex, message.rawMessageHeader.conversationIndex, arguments, expectReply);
        lock.unlock();
        return expectReply ? readDTXMessage(identify) : null;
    }

    // special use
    public void invokeMethod(String selector, List<Object> arguments, int channel,int identify) throws IOException, InstrumentsException {
        lock.lock();
        DTXMessage message = new DTXMessage(selector, arguments);
        message.rawMessageHeader.channelCode = channel;
        message.rawMessageHeader.identifier = identify;
        message.rawMessageHeader.expectsReply = 0;
        message.rawMessageHeader.conversationIndex = 0;
        sendDTXMessage(message);
        logger.debug("send message on channel:{}, selector:{}, identifier:{}, conversationIndex:{}, arguments:{}, expectsReply: false", channel, selector, identify, message.rawMessageHeader.conversationIndex, arguments);
        lock.unlock();
    }

    public void sendDTXMessage(DTXMessage message) throws IOException {
        rawStream.write(message.toBytes());
        logger.debug("\n []=========================>   Sent DTXMessage   ===========================\n{}", message);
    }

   public DTXMessage readDTXMessage(int identifier) throws IOException, InstrumentsException {
       DTXMessage message;
       do {
           message = readDTXMessage();
           if (message == null) {
               throw new EOFException("DTX connection closed while waiting for reply " + identifier);
           }
//           logger.info("============== keep read Message new dtxMessage = {}",message);
           if (message.rawMessageHeader.identifier == identifier){
               return message;
           }

       } while (isRunning);

       return message;
   }

    public DTXMessage readDTXMessage() throws IOException, InstrumentsException {
        DTXMessage message = new DTXMessage();
        byte[] headerBytes;
        headerBytes = rawStream.readNBytes(DTXMessageHeader.STRUCT_SIZE);
        if (headerBytes.length == 0) {
            return null;
        }

        DTXMessageHeader header = DTXMessageHeader.marshal(headerBytes);
        message.rawMessageHeader = header;
        if (header.length == 0) {
            return message;
        }

        byte[] body;
        if (header.fragmentCount > 1) {
            int remainFrag = header.fragmentCount - 1;
            int size = 10 * 1024 * 1024; // 10 MB
            ByteArrayOutputStream output = new ByteArrayOutputStream(size);

            while (remainFrag > 0) {
                byte[] headerBytes1 = rawStream.readNBytes(DTXMessageHeader.STRUCT_SIZE);
                DTXMessageHeader header1 = DTXMessageHeader.marshal(headerBytes1);
                byte[] partBody = rawStream.readNBytes(header1.length);
                output.write(partBody);
                remainFrag -= 1;
            }
            body = output.toByteArray();
        } else {
            body = rawStream.readNBytes(header.length);
        }

        if (header.length < DTXMessagePayloadHeader.STRUCT_SIZE) {
            throw new IOException("Data length error!");
        }

        int from = 0;
        int to = DTXMessagePayloadHeader.STRUCT_SIZE;

        // Payload Header Size 16
        byte[] payloadHeaderSlice = Arrays.copyOfRange(body, from, to);
        DTXMessagePayloadHeader payloadHeader = DTXMessagePayloadHeader.marshal(payloadHeaderSlice);
        message.payloadHeader = payloadHeader;

//        logger.error("======= payloadHeaderSlice =\n{}", HexDump.hexDump2(payloadHeaderSlice));

        if (payloadHeader.totalLength == 0) {
            logger.info("\n=========================↓↓↓↓ Received Empty DTXMessage as payloadHeader.totalLength = 0 ↓↓↓↓===========================");
            logger.info("dtx message.header = \n{}",message.rawMessageHeader);
            return message;
        }


        if (payloadHeader.auxiliaryLength > 0) {
            from = to;
            to = from + DTXMessageAuxiliaryBlockHeader.STRUCT_SIZE;
            byte[] auxiliaryBlockHeaderSlice = Arrays.copyOfRange(body, from, to);
            DTXMessageAuxiliaryBlockHeader auxiliaryBlockHeader = DTXMessageAuxiliaryBlockHeader.marshal(auxiliaryBlockHeaderSlice);
            if (auxiliaryBlockHeader.length > 0) {
                do {
                    from = to;
                    to = from + DTXMessageAuxiliaryHeader.STRUCT_SIZE;
                    byte[] auxiliaryHeaderSlice = Arrays.copyOfRange(body, from, to);
                    DTXMessageAuxiliaryHeader auxiliaryHeader = DTXMessageAuxiliaryHeader.marshal(auxiliaryHeaderSlice);

//                    logger.error("======= body =\n{}", HexDump.hexDump2(body));

                    if (auxiliaryHeader.magic != DTXMessageAuxiliaryHeader.MAGIC_VALUE) {
//                        logger.error("=======payloadHeader.auxiliaryLength={}",payloadHeader.auxiliaryLength);
//                        logger.error("=======payload auxiliaryHeader =\n{}", HexDump.hexDump2(auxiliaryHeaderSlice));
//                        logger.error("======= body =\n{}", HexDump.hexDump2(body));

                        throw new IOException("We must get the magic of auxiliaryHeader");
                    }

                    if (auxiliaryHeader.type == DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.PLIST.getValue()) {
                        from = to;
                        to = from + Integer.BYTES;  // 4
                        byte[] plistLengthBytes = Arrays.copyOfRange(body, from, to);
                        ByteBuffer lengthBuffer = ByteBuffer.wrap(plistLengthBytes);
                        lengthBuffer.order(ByteOrder.LITTLE_ENDIAN);
                        int plistLength = lengthBuffer.getInt();

                        from = to;
                        to = from + plistLength;

                        if (to > body.length) {
                            throw new IOException("plist parse error");
                        }

                        byte[] auxiSlice = Arrays.copyOfRange(body, from, to);
                        NSObject auxiObject;
                        try {
//                          saveBytes(auxiSlice,"iOS18_XCTestConfiguration.bin");
                          auxiObject = PropertyListParser.parse(auxiSlice);
                        } catch (Exception e) {
                            throw new IOException(e);
                        }
                        NSObject unarchiveObject;
                        unarchiveObject = NSKeyedUnarchiver.unarchive(auxiObject);
                        message.auxiliaryObjects.add(unarchiveObject);
                    } else if (auxiliaryHeader.type == DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.U_INT_32.getValue() ||
                            auxiliaryHeader.type == DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.TYPE_5.getValue()) {
                        from = to;
                        to = from + Integer.BYTES; // 4
                        byte[] plistLengthBytes = Arrays.copyOfRange(body, from, to);
                        ByteBuffer lengthBuffer = ByteBuffer.wrap(plistLengthBytes);
                        lengthBuffer.order(ByteOrder.LITTLE_ENDIAN);
                        int data = lengthBuffer.getInt();
                        message.auxiliaryObjects.add(data);
                    } else if (auxiliaryHeader.type == DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.U_INT_64.ordinal() ||
                            auxiliaryHeader.type == DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.TYPE_4.getValue()) {
                        from = to;
                        to = from + Long.BYTES; // 8
                        byte[] plistLengthBytes = Arrays.copyOfRange(body, from, to);
                        ByteBuffer lengthBuffer = ByteBuffer.wrap(plistLengthBytes);
                        lengthBuffer.order(ByteOrder.LITTLE_ENDIAN);
                        long data = lengthBuffer.getLong();
                        message.auxiliaryObjects.add(data);
                    }
                } while (to < auxiliaryBlockHeader.length + DTXMessagePayloadHeader.STRUCT_SIZE + DTXMessageAuxiliaryHeader.STRUCT_SIZE);
            }
        }

        byte[] payloadSlice = Arrays.copyOfRange(body, payloadHeader.auxiliaryLength + DTXMessagePayloadHeader.STRUCT_SIZE, body.length);
        NSObject archivedPayloadObject = null;
        NSObject payloadObject = null;
        try {
//            saveBytes(payloadSlice,"iOS18_XCTestConfiguration.bin");
            archivedPayloadObject = PropertyListParser.parse(payloadSlice);
            try {
                payloadObject = NSKeyedUnarchiver.unarchive(archivedPayloadObject);
            } catch (Exception e) {
                payloadObject = archivedPayloadObject;
            }
        } catch (PropertyListFormatException | ParseException | ParserConfigurationException | SAXException e) { // ignore exceptions
            logger.info("payloadSlice = {}" ,HexDump.hexDump2(payloadSlice));
            throw new InstrumentsException(e);
        }
        message.rawMessageHeader = header;
        message.payloadHeader = payloadHeader;
        message.payloadObject = payloadObject;
        logger.debug("=========================↓↓↓↓ Received DTXMessage ↓↓↓↓===========================\n︎ {}", message);
        return message;
    }

    // only for test or for research
    private void saveBytes(byte[] data,String fileName) {
        try {
            var temp =  new File("/Users/xiao/Desktop/"+fileName);
            FileUtils.writeByteArrayToFile(temp, data);

        } catch (Exception e) {

        }
    }

    @Override
    public void close() throws IOException {
        rawStream.close();
        isRunning = false;
    }
}