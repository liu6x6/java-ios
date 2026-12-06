package com.xiao.ios.lockdown.lockdownService.instrument.message;

import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSObject;
import com.xiao.ios.archive.NSKeyedArchiver;
import struct.JavaStruct;
import struct.StructException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteOrder;
import java.util.Arrays;

public class DTXMessageAuxiliary implements DTXMessageByteConvertable {
    protected DTXMessageAuxiliaryHeader auxiliariesHeader = new DTXMessageAuxiliaryHeader();
    private NSObject auxiliaryBody;
    private byte[] auxiliaryBodyBytes;

    public NSObject getAuxiliaryBody() {
        return auxiliaryBody;
    }

    public void setAuxiliaryBody(NSObject auxiliaryBody) throws IOException {
        this.auxiliaryBody = auxiliaryBody;
        auxiliaryBodyBytes = BinaryPropertyListWriter.writeToArray(NSKeyedArchiver.archive(auxiliaryBody));
    }

    @Override
    public byte[] toBytes() throws StructException, IOException {
        byte[] headerBytes = JavaStruct.pack(this, ByteOrder.LITTLE_ENDIAN);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        output.write(headerBytes);
        output.write(auxiliaryBodyBytes);
        byte[] out = output.toByteArray();

        return out;
    }

    @Override
    public String toString() {
        return "DTXMessageAuxiliary {" +
                " auxiliariesHeader = " + auxiliariesHeader +
                ", auxiliaryBody = " + auxiliaryBody +
                ", auxiliaryBodyBytes = " + Arrays.toString(auxiliaryBodyBytes) +
                '}';
    }
}