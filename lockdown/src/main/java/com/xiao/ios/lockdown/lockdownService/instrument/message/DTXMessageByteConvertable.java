package com.xiao.ios.lockdown.lockdownService.instrument.message;

import struct.StructException;

import java.io.IOException;

public interface DTXMessageByteConvertable {
    byte[] toBytes() throws StructException, IOException;
}
