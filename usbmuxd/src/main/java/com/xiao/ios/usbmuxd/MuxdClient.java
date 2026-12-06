package com.xiao.ios.usbmuxd;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.dd.plist.PropertyListFormatException;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.usbmuxd.exception.PairRecordException;
import com.xiao.ios.usbmuxd.muxdMessage.*;
 import org.apache.commons.lang.SystemUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;

import org.newsclub.net.unix.AFUNIXSocket;
import org.newsclub.net.unix.AFUNIXSocketAddress;
import org.xml.sax.SAXException;
import struct.JavaStruct;
import struct.StructException;

import javax.xml.parsers.ParserConfigurationException;
import java.net.Socket;
import java.nio.ByteOrder;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

public class MuxdClient implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(MuxdClient.class);

    private Stream usbmuxdStream;

    private PairRecord pairRecord;

    public MuxdClient() {
        usbmuxdStream = connectStream("-", "???");
    }

    public MuxdClient(String deviceId, String info) {
        usbmuxdStream = connectStream(deviceId, info);
    }

    public MuxdClient(Stream stream) {
        usbmuxdStream = stream;
    }

    public Stream getUsbmuxdStream() {
        return usbmuxdStream;
    }

    // connect usbmuxd
    private static Stream connectStream(String deviceId, String info) {
        Socket socket = null;
        try {
            if (SystemUtils.IS_OS_WINDOWS) {
                socket = new Socket(MuxdConfig.getHost(), MuxdConfig.getPort());
            } else {
                socket = AFUNIXSocket.connectTo(AFUNIXSocketAddress.of(new File(MuxdConfig.getSocketPath())));
            }
        } catch (IOException e) {
            logger.error("Could not create socket connection to usbmuxd", e);
        }
        return new Stream(socket, deviceId, info);
    }

    public MuxdDeviceInfos getDevice(String udid) {
        List<MuxdDeviceInfos> devices = listDevice();
        for (MuxdDeviceInfos d : devices) {
            if (d.getUDID().equalsIgnoreCase(udid.toLowerCase())) {
                return d;
            }
        }
        return null;
    }

    // we could add connection type for the device
    public List<MuxdDeviceInfos> listDevice() {
        RequestMessage m = new RequestMessage();
        m.messageType = MessageType.LIST_DEVICES;
        writeMuxMessage(m, 1);
        ListDevicesMessage message = readMuxMessage(ListDevicesMessage.class);

        List<MuxdDeviceInfos> devices = new ArrayList<>();
        for (AttachedMessage message1 : message.deviceList) {
            MuxdDeviceInfos device = new MuxdDeviceInfos(message1);
            devices.add(device);
        }
        return devices;
    }

    public List<MuxdDeviceInfos> listDevice(ConnectionType type) {
        RequestMessage m = new RequestMessage();
        m.messageType = MessageType.LIST_DEVICES;
        writeMuxMessage(m, 1);
        ListDevicesMessage message = readMuxMessage(ListDevicesMessage.class);

        List<MuxdDeviceInfos> devices = new ArrayList<>();
        for (AttachedMessage message1 : message.deviceList) {
            MuxdDeviceInfos device = new MuxdDeviceInfos(message1);
            if (device.getConnectionType() == type) {
                devices.add(device);
            }
        }
        return devices;
    }

    public String readBuid() {
        RequestMessage m = new RequestMessage();
        m.messageType = MessageType.READ_BUID;
        writeMuxMessage(m, 1);
        BUIDMessage response = readMuxMessage(BUIDMessage.class);
        return response.BUID;
    }

    public PairRecord readPairRecordData(MuxdDeviceInfos device) throws PairRecordException {
        ReadPairRecordMessage m = new ReadPairRecordMessage();
        m.setPairRecordID(device.getUDID());
        writeMuxMessage(m, 1);
        NSDictionary obj = (NSDictionary) readMuxMessage();
        ReadPairRecordDataMessage response = new ReadPairRecordDataMessage(obj);
        PairRecordData pairRecordData = response.pairRecordData;

        try {
            return PairRecord.readFromData(pairRecordData.bytes);
        } catch (Exception e) {
            throw new PairRecordException("readPairRecordData", e);
        }
    }




    public boolean connect(int deviceId, int port) {
        ConnectMessage message = new ConnectMessage((short) port);
        message.deviceID = deviceId;
        writeMuxMessage(message, 1);
        ResultMessage resultMessage = readMuxMessage(ResultMessage.class);
        return resultMessage.Number == MuxError.SUCCESS;
    }

    // Do we need disconnected?
    public void connect(MuxdDeviceInfos device, int port, boolean enableSsl) {
        // TODO
    }


    public void waitForMuxer() {
        if (SystemUtils.IS_OS_LINUX) {
            while (!isUsbMuxdRunning()) {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    public void waitForReboot(MuxdDeviceInfos device) {
        // TODO
    }

    public void addListener() {
        // TODO
    }

    public void writeMuxMessage(Message message, int tag) {
        MuxdMessage muxMessage = new MuxdMessage(message);
        muxMessage.updateTag(tag);
        try {
            usbmuxdStream.write(muxMessage.toXMLPropertyListBytes());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public <T> T readMuxMessage(Class<T> classOfT) {
        try {
            byte[] header = usbmuxdStream.readNBytes(MuxMessageHeader.headerLength);
            MuxMessageHeader f2 = new MuxMessageHeader();
            JavaStruct.unpack(f2, header, ByteOrder.LITTLE_ENDIAN);
            // TODO: Type Check
            byte[] body = usbmuxdStream.readNBytes(f2.length - MuxMessageHeader.headerLength);
            return (new MessageParser()).parseMessagePlistBytes(body, classOfT);
        } catch (IOException | StructException e) {
            logger.error("readMuxMessage {}", classOfT, e);
        }
        return null;
    }

    private NSObject readMuxMessage() {
        try {
            byte[] header = usbmuxdStream.readNBytes(MuxMessageHeader.headerLength);
            MuxMessageHeader f2 = new MuxMessageHeader();
            JavaStruct.unpack(f2, header, ByteOrder.LITTLE_ENDIAN);
            // TODO: Type Check
            byte[] body = usbmuxdStream.readNBytes(f2.length - MuxMessageHeader.headerLength);
            return PropertyListParser.parse(body);
        } catch (IOException | StructException | ParserConfigurationException | SAXException | ParseException | PropertyListFormatException e) {
            logger.error("readMuxMessage", e);
        }
        return null;
    }

    private static boolean isUsbMuxdRunning() {
        if (SystemUtils.IS_OS_LINUX) {
            return false;
        }
        File usbMuxd = new File(MuxdInfo.DEFAULT_MUXER_SOCKET_FILE);
        if (!usbMuxd.exists()) {
            return false;
        }
        try (AFUNIXSocket socket = AFUNIXSocket.newInstance()) {
            socket.connect(AFUNIXSocketAddress.of(usbMuxd));
        } catch (Exception e) {
            logger.info("could not connect usbmuxd", e);
            return false;
        }
        return true;
    }

    public PairRecord getPairRecord() {
        return pairRecord;
    }

    public void setPairRecord(PairRecord pairRecord) {
        this.pairRecord = pairRecord;
    }

    @Override
    public void close() throws IOException {
        if(usbmuxdStream!=null) {
            usbmuxdStream.close();
            usbmuxdStream=null;
        }
    }
}
