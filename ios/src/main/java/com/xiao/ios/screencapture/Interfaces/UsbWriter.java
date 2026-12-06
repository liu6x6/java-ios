package com.xiao.ios.screencapture.Interfaces;

import java.io.IOException;

public interface UsbWriter {
    void  writeDataToUsb(byte[] data) throws InterruptedException, IOException;
}
