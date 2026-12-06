package com.xiao.ios.lockdown.lockdownService.afc.message;

import com.xiao.ios.lockdown.lockdownService.afc.AFC;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class AFCStatusResponse extends AFCResponse {

    public AFCStatusResponse(AFCMessage message) {
        super(message);
        if (message.header.operation == AFC.Operations.STATUS) {
            ByteBuffer buffer = ByteBuffer.wrap(message.data);
            buffer.order(ByteOrder.LITTLE_ENDIAN);
        }
    }
}