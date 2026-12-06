package com.xiao.ios.screencapture.Interfaces;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.coreMedia.AVFileWriterException;
import com.xiao.ios.screencapture.coreMedia.CMSampleBufferException;
import com.xiao.ios.screencapture.packet.PacketException;

import java.io.IOException;

public interface UsbDataReceiver {
    void receiveData(byte[] data) throws QuickTimeException, AVFileWriterException, IOException, NSNumberException, CMSampleBufferException, PacketException, InterruptedException;
    void closeSession() throws InterruptedException, IOException;
}
