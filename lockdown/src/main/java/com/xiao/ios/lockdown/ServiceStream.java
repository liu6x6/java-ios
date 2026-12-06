package com.xiao.ios.lockdown;

import com.xiao.ios.usbmuxd.muxdMessage.Stream;

import java.io.Closeable;
import java.io.IOException;

public abstract class ServiceStream implements Closeable {

    private final Stream rawStream;

    protected ServiceStream(Stream rawStream) {
        this.rawStream = rawStream;
    }

    public Stream getRawStream() {
        return rawStream;
    }

    @Override
    public void close() throws IOException {
        rawStream.close();
    }
}
