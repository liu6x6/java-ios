package com.xiao.ios.lockdown.lockdownService.afc.message;

import com.xiao.ios.lockdown.lockdownService.afc.AFC;
import com.xiao.ios.lockdown.lockdownService.afc.AFCHeader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AFCMessage {
    public AFCHeader header;
    public byte[] data;
    public byte[] extraData;

    public AFCMessage() {
    }

    public long getFileHandle() {
        if (header.operation == AFC.Operations.FILE_OPEN_RES) {
            ByteBuffer buffer = ByteBuffer.wrap(data);
            buffer.order(ByteOrder.LITTLE_ENDIAN);
            return buffer.getLong();
        }
        return -1;
    }

    public AFCMessage(long packetNumber, long operation, byte[] data, byte[] extraData) {
        this.header = new AFCHeader(packetNumber, operation, data, extraData);
        this.data = data;
        this.extraData = extraData;
    }

    public AFCMessage(AFCHeader header, byte[] data, byte[] extraData) {
        this.header = header;
        this.data = data;
        this.extraData = extraData;
    }

    public byte[] unmarshal() {
        int length = AFCHeader.HEADER_SIZE;

        if (data != null) {
            length += data.length;
        }

        if (extraData != null) {
            length += extraData.length;
        }

        ByteBuffer buffer = ByteBuffer.allocate(length);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(header.unmarshal());

        if (data != null) {
            buffer.put(data);
        }

        if (extraData != null) {
            buffer.put(extraData);
        }
        return buffer.array();
    }


    public long getDataLongValue() {
        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        return buffer.getLong();
    }

    public static Boolean messageStatus(AFCMessage message) {
        if (message.isStatusMessage()) {
            message.getDataLongValue();
        }
        return false;
    }


    // MessageType Check
    public boolean isStatusMessage() {
        return header.operation == AFC.Operations.STATUS;
    }

    public boolean isDataMessage() {
        return header.operation != AFC.Operations.DATA;
    }

    public boolean isFileOpenResult() {
        return header.operation == AFC.Operations.FILE_OPEN_RES;
    }
}