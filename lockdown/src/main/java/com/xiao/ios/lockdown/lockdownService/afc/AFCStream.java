package com.xiao.ios.lockdown.lockdownService.afc;

import com.google.common.io.BaseEncoding;
import com.xiao.ios.lockdown.lockdownService.afc.message.AFCMessage;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class AFCStream extends LockdownStream {
    private final static Logger logger = LoggerFactory.getLogger(AFCStream.class);

    public int packetNum = 0;

    public AFCStream(Stream stream) {
        super(stream);
    }

    public final void send(long operation, byte[] data, byte[] payload) throws IOException {

        AFCMessage message = new AFCMessage(packetNum, operation, data, payload);
        packetNum ++;
        byte[] bytes = message.unmarshal();
        logger.debug(" ================");
        logger.info("send AFC data = \n{}", HexDump.hexDump2(bytes));

        getRawStream().write(bytes);
    }

    public final void send(AFCMessage message) throws IOException {
        packetNum ++;
        byte[] bytes = message.unmarshal();
        logger.debug(" ================");
        logger.info("send AFC data = \n{}", HexDump.hexDump2(bytes));

        getRawStream().write(bytes);
    }

    public final AFCMessage receiveAFCMessage() throws IOException {
        byte[] headerBytes = getRawStream().readNBytes(AFCHeader.HEADER_SIZE);
        if (headerBytes.length == 0) {
            throw new IOException("read header bytes exception");
        }
        AFCHeader header = AFCHeader.marshal(headerBytes);
        AFCMessage message = new AFCMessage();
        message.header = header;

        int dataLength = (int) (header.thisLength - AFCHeader.HEADER_SIZE);
        if (dataLength > 0) {
            message.data = getRawStream().readNBytes(dataLength);
        }

        int payloadLength = (int) (header.entireLength - header.thisLength);
        if (payloadLength > 0) {
            message.extraData = getRawStream().readNBytes(payloadLength);
        }
        return message;
    }

    public static String bytesToHex(byte[] bytes) {
        if (bytes == null) {
            return "";
        }
        return BaseEncoding.base16().lowerCase().encode(bytes);
    }

}
