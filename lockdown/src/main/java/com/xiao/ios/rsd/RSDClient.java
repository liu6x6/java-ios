package com.xiao.ios.rsd;

import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;

import java.io.IOException;

// Factory will be better?
public class RSDClient  {
    private RSDClient() {
    }

    public static LockdownStream createRSDLockdownStream(String host, int port, String info) throws RemoteServiceConnectionException {
        try {
            return new LockdownStream(new Stream(host, port, "RSD-" + info));
        } catch (IOException e) {
            throw new RemoteServiceConnectionException("Couldn't connect RSD host = " + host + ", port = " + port, e);
        }

    }

    public static LockdownStream createRSDLockdownStream(String deviceId,String host, int port, String info,boolean keepAlive) throws RemoteServiceConnectionException {
        Stream stream = null;
        try {
            stream = new Stream(host, port, deviceId, "RSD-" + info);
            stream.getSocket().setKeepAlive(keepAlive);
            return new LockdownStream(stream);
        } catch (IOException e) {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException closeError) {
                    e.addSuppressed(closeError);
                }
            }
            throw new RemoteServiceConnectionException("Couldn't connect RSD host = " + host + ", port = " + port, e);
        }

    }
}
