package com.xiao.ios.common;

import com.dd.plist.*;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Arrays;

public class LockdownServiceConnection {

    static Logger logger = LoggerFactory.getLogger(LockdownServiceConnection.class);

    public final Socket socket;
    public final MuxdDeviceInfos muxdDevice;

    public LockdownServiceConnection(Socket socket) {
        this.socket = socket;
        this.muxdDevice = null;
    }
    public LockdownServiceConnection(Socket socket, MuxdDeviceInfos muxdDevice) {
        this.socket = socket;
        this.muxdDevice = muxdDevice;
    }

    public static LockdownServiceConnection createConnectionUsingTcp(InetAddress address, int port) throws IOException {
        Socket socket = com.xiao.ios.usbmuxd.DeviceEndpoints.connect(address.getHostAddress(), port);
        return new LockdownServiceConnection(socket);
    }

    private byte[] receive(int length) throws IOException {
        logger.debug("Receive length: {}", length);
        InputStream inputStream = this.socket.getInputStream();
        byte[] data = new byte[length];
        int read = inputStream.read(data);
        logger.debug("Receive length: {}", read);
        return Arrays.copyOfRange(data, 0, read);
    }

    public void send(byte[] data) throws IOException {
        OutputStream outputStream = this.socket.getOutputStream();
        outputStream.write(data);
        outputStream.flush();
    }

    public NSObject sendReceivePlist(NSObject plist, boolean isBinaryPlist) throws IOException, PropertyListFormatException, ParseException, ParserConfigurationException, SAXException {
        sendPlist(plist, isBinaryPlist);
        return receivePlist();
    }

    public byte[] receiveAll(int length) throws IOException {
        return receive(length);
    }

    public void sendPlist(NSObject plist, boolean isBinaryPlist) throws IOException {
        byte[] bytes = isBinaryPlist ? BinaryPropertyListWriter.writeToArray(plist) : plist.toXMLPropertyList().getBytes(StandardCharsets.UTF_8);
        logger.debug("Send plist: {}", plist);
        ByteBuffer buffer = ByteBuffer.allocate(4 + bytes.length);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(bytes.length);
        buffer.put(bytes);
        send(buffer.array());
    }

    private NSObject receivePlist() throws IOException, PropertyListFormatException, ParseException, ParserConfigurationException, SAXException {
        byte[] header = receive(4);
        ByteBuffer buffer = ByteBuffer.wrap(header);
        buffer.order(ByteOrder.BIG_ENDIAN);
        int length = buffer.getInt();
        byte[] body = receive(length);
        NSObject plist = PropertyListParser.parse(body);
        logger.debug("Receive plist: {}", plist);
        return plist;
    }

    public void close() throws IOException {
        this.socket.close();
    }
}