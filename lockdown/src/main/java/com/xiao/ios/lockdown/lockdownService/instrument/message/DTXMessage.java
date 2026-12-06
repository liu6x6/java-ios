package com.xiao.ios.lockdown.lockdownService.instrument.message;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.lockdown.lockdownService.instrument.xcuitest.XCTestConfiguration17;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.PlistUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;

import org.json.simple.JSONObject;

public class DTXMessage implements DTXMessageByteConvertable {

    private static final Logger logger = LoggerFactory.getLogger(DTXMessage.class);
    private static final int EXPECTS_REPLY_MASK = 0x1000;

    public DTXMessageType messageType; // 32
    public DTXMessageHeader rawMessageHeader = new DTXMessageHeader(true);
    public DTXMessagePayloadHeader payloadHeader = new DTXMessagePayloadHeader();
    public NSObject payloadObject; // could be NSString(selector) or NSDictionary(return result)
    public String selector;
    public DTXMessageAuxiliaryBlockHeader auxiliaryBlockHeader;
    public List<Object> auxiliaryObjects = new ArrayList<>();
    public NSDictionary auxiliaryPromoted;
    int compressionType;               // 32
    int status;                        // 32

    private boolean isEmpty = false;


    public DTXMessage(String selector, List<Object> objectArguments) {
        this.messageType = DTXMessageType.INVOKE_METHOD_REQUEST;
        this.rawMessageHeader.expectsReply = 1;
        this.auxiliaryObjects = objectArguments;
        this.selector = selector;
        this.payloadObject = new NSString(selector);
        this.auxiliaryBlockHeader  = new DTXMessageAuxiliaryBlockHeader();
    }

    public DTXMessage() {}

    // for iOS17+ need return an empty dtx message for the request channel
    // 48 bytes
    public static DTXMessage createEmptyDtxMessage() {
        DTXMessage dtxMessage = new DTXMessage();

        DTXMessageHeader dtxMessageHeader = DTXMessageHeader.createEmpty();
        dtxMessage.rawMessageHeader = dtxMessageHeader;

        DTXMessagePayloadHeader payloadHeader = new DTXMessagePayloadHeader();
        payloadHeader.totalLength = 0;
        payloadHeader.auxiliaryLength = 0;
        payloadHeader.flags = 0;

        dtxMessage.payloadHeader = payloadHeader;
        dtxMessage.auxiliaryBlockHeader = null;
        dtxMessage.isEmpty = true;

        return dtxMessage;
    }

    // do not have selector
    // only payloadObject
    public DTXMessage(NSObject object) {
        this.messageType = DTXMessageType.INVOKE_METHOD_RESULT;
        this.rawMessageHeader.expectsReply = 0;
        this.rawMessageHeader.conversationIndex = 1;
        this.rawMessageHeader.channelCode = 0;
        this.auxiliaryObjects = null;
        this.selector = "";// no selector
        this.payloadObject = object;
        this.payloadHeader.flags = 3;
        updateHeaderForPayloadObject();

    }

    public DTXMessage responseMessage( XCTestConfiguration17 testConfiguration) {
        DTXMessage message = new DTXMessage();
        DTXMessageHeader header = DTXMessageHeader.createEmpty();
        header.expectsReply = 0;
        header.identifier =  this.rawMessageHeader.identifier;
        header.conversationIndex = this.rawMessageHeader.conversationIndex + 1;
        header.channelCode = this.rawMessageHeader.channelCode;
        message.rawMessageHeader = header;

        message.messageType = DTXMessageType.INVOKE_METHOD_RESULT;

        message.auxiliaryObjects = null;
        message.selector = "";// no selector
        message.payloadObject = testConfiguration;
        message.payloadHeader.flags = 3;
        message.updateHeaderForPayloadObject();

        return message;
    }

    // TBD
    private void updateHeaderForPayloadObject() {
        this.auxiliaryBlockHeader = null;

    }

    public static DTXMessage fromBytes(byte[] data) throws IOException, InstrumentsException {
        var index = 0;
        DTXMessage message = new DTXMessage();
        // read data one by one

        // rawMessageHeader
        // auxiliaryBlockHeader.toBytes()
        // auxiliaryBytes
        byte[] rawMessageHeader = ByteArrayUtil.copyArrayFromStart(data,DTXMessageHeader.STRUCT_SIZE);
        message.rawMessageHeader = DTXMessageHeader.marshal(rawMessageHeader);
        index += 15;

        // payloadHeader
        byte[] bytes = ByteArrayUtil.readArray(data,index,DTXMessagePayloadHeader.STRUCT_SIZE);
        DTXMessagePayloadHeader payloadHeader = new DTXMessagePayloadHeader();
        payloadHeader = DTXMessagePayloadHeader.marshal(bytes);
        message.payloadHeader = payloadHeader;



        return message;
    }

    private byte[] emptyBytes() throws IOException {

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        buffer.write(rawMessageHeader.toBytes());
        buffer.write(payloadHeader.toBytes());
//        buffer.write(blockHeader.toBytes());
        return buffer.toByteArray();
    }

    @Override
    public byte[] toBytes() throws IOException {
        if (isEmpty) {
            return emptyBytes();
        }
        byte[] auxiliaryBytes = getDTXAuxiliaryData(auxiliaryObjects);
        NSObject payload = NSKeyedArchiver.archive(payloadObject);
        byte[] payloadData = BinaryPropertyListWriter.writeToArray(payload);

        DTXMessageAuxiliaryBlockHeader blockHeader = new DTXMessageAuxiliaryBlockHeader();
        this.auxiliaryBlockHeader = blockHeader;
        // buffSize is 0x1F0, 0x2F0, 0x3F0, 0x4F0，
        // gap is 0x100
        if (auxiliaryBytes != null && auxiliaryBytes.length > 0) {
            long bufferSize = 0x1F0;
            while(bufferSize < auxiliaryBytes.length) {
                bufferSize += 0x100;
            }

            blockHeader.length = auxiliaryBytes.length;
            blockHeader.bufferSize = bufferSize;// 496
        } else {
            blockHeader.bufferSize = 0x1F0;// 496
            blockHeader.length = 0;
        }

        if (payloadHeader.flags == 0 ){
            payloadHeader.flags = 2; // need update here
        }

        if (this.rawMessageHeader.expectsReply == 1) {
//            payloadHeader.flags = 2 | EXPECTS_REPLY_MASK; // why we need add EXPECTS_REPLY_MASK ???
            payloadHeader.flags = 2;
        }

        if (auxiliaryBytes == null) {
            payloadHeader.auxiliaryLength = 0;
            payloadHeader.totalLength = payloadData.length;
        } else{
            payloadHeader.auxiliaryLength = (int) blockHeader.length + DTXMessageAuxiliaryBlockHeader.STRUCT_SIZE;
            payloadHeader.totalLength = (long) payloadHeader.auxiliaryLength + payloadData.length;
        }
        rawMessageHeader.length = (int) payloadHeader.totalLength + DTXMessagePayloadHeader.STRUCT_SIZE;
        rawMessageHeader.fragmentCount = 1;

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        buffer.write(rawMessageHeader.toBytes());
        buffer.write(payloadHeader.toBytes());
        if (auxiliaryBytes != null) {
            buffer.write(blockHeader.toBytes());
            if (blockHeader.length > 0) {
                buffer.write(auxiliaryBytes);
            }
        }
        buffer.write(payloadData);
        return buffer.toByteArray();
    }

    @Override
    public String toString() {
        String payloadDesc = "";
        if (payloadObject instanceof NSDictionary) {
            NSDictionary payloadDic = (NSDictionary) payloadObject;
            // Convert NSDictionary to Map
            Map<String, NSObject> map = new HashMap<>();
            String[] allKeys = payloadDic.allKeys();
            for (String key : allKeys) {
                map.put(key, payloadDic.objectForKey(key));
            }

            // Create a JSONObject and put all values from the map into it
            JSONObject jsonObject = new JSONObject();
            for (Map.Entry<String, NSObject> entry : map.entrySet()) {
                jsonObject.put(entry.getKey(), PlistUtils.toDisplayString(entry.getValue()));
            }
            // Convert JSONObject to String
            payloadDesc = jsonObject.toJSONString();
        } else if (payloadObject instanceof NSArray) {
            NSArray array = (NSArray) payloadObject;
            logger.info("array count: {}", array.count());
            for (NSObject obj : array.getArray()) {
                if (obj instanceof NSDictionary) {
                    NSDictionary dic1 = (NSDictionary) obj;
                    // Convert NSDictionary to Map
                    Map<String, NSObject> map = new HashMap<>();
                    String[] allKeys = dic1.allKeys();
                    for (String key : allKeys) {
                        map.put(key, dic1.objectForKey(key));
                    }

                    // Create a JSONObject and put all values from the map into it
                    JSONObject jsonObject = new JSONObject();
                    for (Map.Entry<String, NSObject> entry : map.entrySet()) {
                        jsonObject.put(entry.getKey(), PlistUtils.toDisplayString(entry.getValue()));
                    }
                    // Convert JSONObject to String
                    String str = jsonObject.toJSONString();
                    logger.info("array object: {}", str);
                }
            }
        }

        StringBuilder auxObjectDesc = new StringBuilder();
        auxObjectDesc.append("------------------------------ AuxiliaryObjects begin ---------------------------------\n");
        if (auxiliaryObjects != null && auxiliaryObjects.size() > 0) {
            Object[] o = auxiliaryObjects.toArray();
            for (int i = 0; i < o.length; i++) {
                auxObjectDesc.append(">>> index [").append(i).append("] : ")
                        .append(o[i] instanceof NSObject value ? PlistUtils.toDisplayString(value) : o[i]).append("\n");
            }
        }
        auxObjectDesc.append("------------------------------ AuxiliaryObjects end ---------------------------------\n");
        String payloadString = payloadObject == null? "null \n" :  payloadObject.toXMLPropertyList() + "\n";
        String auxiliaryBlockHeaderString = auxiliaryBlockHeader == null? "null \n" : auxiliaryBlockHeader + "\n";
        String messageTypeString = messageType == null? "null" :  messageType + "(" + messageType.getRawType() + ")";

        return " DtxMessage : { " + "\n" +
                "messageName = " + getMessageName() + "\n" +
                "messageType = " + messageTypeString + "\n" +
                 rawMessageHeader.toString() + "\n" +
                 payloadHeader.toString() + "\n" +
                "Payload : \n" +   payloadString +
                "auxiliaryBlockHeader = " + auxiliaryBlockHeaderString +
                auxObjectDesc +
                "} \n" ;
    }

    private String getMessageName() {
        if (payloadObject instanceof NSString) {
            return payloadObject.toString();
        }else {
            return "null";
        }
//        return payloadObject == null ? "null " : payloadObject.toString();
    }

    private byte[] getDTXAuxiliaryData(Collection<Object> auxiliaryObjects) throws IOException {
        if (auxiliaryObjects == null || auxiliaryObjects.isEmpty()) {
            return null;
        }

        ByteArrayOutputStream auxiliaryBuffer = new ByteArrayOutputStream();
        for (Object object : auxiliaryObjects) {
            DTXMessageAuxiliaryHeader header = new DTXMessageAuxiliaryHeader();
            header.magic = DTXMessageAuxiliaryHeader.MAGIC_VALUE;
            if (object instanceof NSNumber) {
                if (((NSNumber) object).intValue() <= 65535) {
                    header.type = DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.U_INT_32.getValue();
                    auxiliaryBuffer.writeBytes(header.toBytes());

                    ByteBuffer lengthBuff = ByteBuffer.allocate(Integer.BYTES);
                    lengthBuff.order(ByteOrder.LITTLE_ENDIAN);
                    lengthBuff.putInt(((NSNumber) object).intValue());
                    auxiliaryBuffer.write(lengthBuff.array());
                } else {
                    header.type = DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.U_INT_64.getValue();
                    auxiliaryBuffer.writeBytes(header.toBytes());

                    ByteBuffer longBuffer = ByteBuffer.allocate(Long.BYTES);
                    longBuffer.order(ByteOrder.LITTLE_ENDIAN);
                    longBuffer.putLong(((NSNumber) object).longValue());
                    auxiliaryBuffer.write(longBuffer.array());
                }
            } else {
                header.type = DTXMessageAuxiliaryHeader.DTXAuxiliaryHeaderType.PLIST.getValue();
                auxiliaryBuffer.writeBytes(header.toBytes());

                NSObject archivedObject = NSKeyedArchiver.archive(object);
                byte[] bytes = BinaryPropertyListWriter.writeToArray(archivedObject);
                ByteBuffer lengthBuffer = ByteBuffer.allocate(Integer.BYTES);
                lengthBuffer.order(java.nio.ByteOrder.LITTLE_ENDIAN);
                lengthBuffer.putInt(bytes.length);
                auxiliaryBuffer.write(lengthBuffer.array());
                auxiliaryBuffer.write(bytes);
            }
        }
        return auxiliaryBuffer.toByteArray();
    }
}
