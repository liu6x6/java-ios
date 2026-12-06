package com.xiao.ios.usbmuxd.muxdMessage;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.URI;
import java.util.List;

import static org.testng.Assert.assertEquals;

public class StreamProxyTest {
    @DataProvider
    public Object[][] constructors() {
        return new Object[][]{{false}, {true}};
    }

    @Test(dataProvider = "constructors")
    public void deviceConnectionsBypassProxySelector(boolean trackDeviceId) throws Exception {
        ProxySelector previous = ProxySelector.getDefault();
        ProxySelector.setDefault(new ProxySelector() {
            @Override
            public List<Proxy> select(URI uri) {
                throw new AssertionError("Device connection attempted to use a proxy: " + uri);
            }

            @Override
            public void connectFailed(URI uri, SocketAddress address, IOException error) {
                throw new AssertionError(error);
            }
        });
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            server.setSoTimeout(3000);
            String host = server.getInetAddress().getHostAddress();
            try (Stream stream = trackDeviceId
                    ? new Stream(host, server.getLocalPort(), "test-device", "direct connection test")
                    : new Stream(host, server.getLocalPort(), "direct connection test");
                 Socket peer = server.accept()) {
                peer.setSoTimeout(3000);
                stream.getSocket().setSoTimeout(3000);
                assertEquals(stream.getSocket().getRemoteSocketAddress(),
                        new InetSocketAddress(host, server.getLocalPort()));
                stream.write(new byte[]{1, 2});
                assertEquals(peer.getInputStream().readNBytes(2), new byte[]{1, 2});
                peer.getOutputStream().write(3);
                assertEquals(stream.read(), 3);
            }
        } finally {
            ProxySelector.setDefault(previous);
        }
    }
}
