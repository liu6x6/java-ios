package com.xiao.ios.screencapture.Interfaces;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.coreMedia.AVFileWriterException;
import com.xiao.ios.screencapture.coreMedia.CMSampleBuffer;

import java.io.IOException;

public interface CmSampleBufConsumer {
    void consume(CMSampleBuffer cmSampleBuffer) throws QuickTimeException, AVFileWriterException, IOException, InterruptedException;
    void stop();
}