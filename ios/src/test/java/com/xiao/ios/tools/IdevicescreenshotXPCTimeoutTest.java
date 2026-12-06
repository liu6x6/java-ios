package com.xiao.ios.tools;

import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsClient;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ControlChannel;
import com.xiao.ios.lockdown.lockdownService.instrument.channel.ScreenshotChannel;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import org.mockito.MockedStatic;
import org.testng.annotations.Test;

import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.*;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

public class IdevicescreenshotXPCTimeoutTest {
    @Test
    public void timesOutStalledScreenshotAndClosesWithoutWaitingForChannelCancellation() throws Exception {
        ScheduledExecutorService deadline = Executors.newSingleThreadScheduledExecutor();
        try (ServerSocket server = new ServerSocket(0);
             Stream raw = new Stream("127.0.0.1", server.getLocalPort(), "screenshot-timeout-test");
             Socket peer = server.accept();
             MockedStatic<Entrance> entrance = mockStatic(Entrance.class);
             MockedStatic<InstrumentsClient> factory = mockStatic(InstrumentsClient.class)) {
            deadline.schedule(() -> {
                try {
                    peer.close();
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }, 35, TimeUnit.SECONDS);

            RsdDevice device = new RsdDevice("", "test-device");
            device.trustedRsd = mock(RemoteServiceDiscoveryService.class);
            when(device.trustedRsd.getServicePort(Instruments.RSD_SERVICE_NAME)).thenReturn(12345);
            entrance.when(Entrance::getDeviceManager).thenReturn(Map.of("test-device", device));

            DTXMessageStream dtx = new DTXMessageStream(new LockdownStream(raw));
            InstrumentsClient client = mock(InstrumentsClient.class);
            ControlChannel control = mock(ControlChannel.class);
            ScreenshotChannel channel = mock(ScreenshotChannel.class);
            when(client.getStream()).thenReturn(dtx);
            when(client.getControlChannel()).thenReturn(control);
            when(control.requestChannel(ScreenshotChannel.class, Instruments.SERVICE.SCREENSHOT,
                    InstrumentsClient.ChannelCode.Screenshot)).thenReturn(channel);
            when(channel.getScreenshot()).thenAnswer(invocation -> {
                dtx.readDTXMessage(9);
                throw new AssertionError("Expected a screenshot receive timeout");
            });
            doAnswer(invocation -> {
                raw.close();
                return null;
            }).when(client).close();
            factory.when(() -> InstrumentsClient.create(null, null, 12345)).thenReturn(client);

            Socket socket = raw.getSocket();
            IdevicescreenshotXPC screenshot = new IdevicescreenshotXPC("test-device") {
                @Override
                public void prepareDevice() {
                }
            };
            expectThrows(SocketTimeoutException.class, screenshot::takeScreenshot);
            assertTrue(socket.isClosed());
            verify(control, never()).cancelChannel(anyInt());
            verify(client).close();
        } finally {
            deadline.shutdownNow();
        }
    }
}
