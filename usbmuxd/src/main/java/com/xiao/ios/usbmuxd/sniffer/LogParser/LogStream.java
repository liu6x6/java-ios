package com.xiao.ios.usbmuxd.sniffer.LogParser;

import com.xiao.ios.usbmuxd.muxdMessage.Stream;

import java.io.File;
import java.io.InputStream;

public class LogStream extends Stream {
    private InputStream inputStream;

    public LogStream(File file) {
        super(file, "LogStream");
    }

    public void setInputStream(InputStream inputStream) {
        this.inputStream = inputStream;
    }

    @Override
    public InputStream getInputStream() {
        return inputStream;
    }
}
