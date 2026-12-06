package com.xiao.ios.lockdown.lockdownService.webinspector;

import com.dd.plist.*;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownServiceEntryStream;
import com.xiao.ios.lockdown.message.LockdownResponse;
import com.xiao.ios.lockdown.message.StartServiceResponse;
import com.xiao.ios.usbmuxd.DeviceSSLSocketFactory;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.muxdMessage.PairRecord;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import org.mockito.InOrder;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.testng.Assert.*;

public class WebInspectorTransportTest {
    @DataProvider public Object[][] serviceTimeouts() {
        return new Object[][]{{0}, {125}};
    }

    @Test(dataProvider = "serviceTimeouts")
    public void appliesReadTimeoutBeforeServiceConnectAndTlsWithoutChangingLegacyDefault(int timeout) throws Exception {
        MuxdClient initial = mock(MuxdClient.class);
        MuxdClient service = mock(MuxdClient.class);
        MuxdDeviceInfos device = mock(MuxdDeviceInfos.class);
        Stream initialRaw = mock(Stream.class);
        Stream serviceRaw = mock(Stream.class);
        Socket initialSocket = mock(Socket.class);
        Socket serviceSocket = mock(Socket.class);
        PairRecord pair = mock(PairRecord.class);
        when(device.getUDID()).thenReturn("test-device");
        when(device.getDeviceID()).thenReturn(7);
        when(initial.getUsbmuxdStream()).thenReturn(initialRaw);
        when(initialRaw.getSocket()).thenReturn(initialSocket);
        when(initial.readPairRecordData(device)).thenReturn(pair);
        when(initial.getPairRecord()).thenReturn(pair);
        when(initial.connect(eq(7), anyInt())).thenReturn(true);
        when(service.getUsbmuxdStream()).thenReturn(serviceRaw);
        when(serviceRaw.getSocket()).thenReturn(serviceSocket);
        when(service.connect(7, 1234)).thenReturn(true);
        StartServiceResponse started = mock(StartServiceResponse.class);
        when(started.getPort()).thenReturn(1234);
        when(started.getService()).thenReturn(WebInspectorTransport.SERVICE_NAME);
        when(started.isEnableServiceSSL()).thenReturn(true);
        NSDictionary stopped = new NSDictionary();
        stopped.put("Request", "StopSession");
        try (MockedConstruction<LockdownServiceEntryStream> entries = mockConstruction(LockdownServiceEntryStream.class, (entry, context) -> {
                 when(entry.startService(WebInspectorTransport.SERVICE_NAME, null)).thenReturn(started);
                 when(entry.stopSession("session")).thenReturn(new LockdownResponse<>(stopped));
             });
             MockedConstruction<DeviceSSLSocketFactory> ssl = mockConstruction(DeviceSSLSocketFactory.class);
             MockedStatic<MuxdDeviceClientFactory> factory = mockStatic(MuxdDeviceClientFactory.class)) {
            factory.when(() -> MuxdDeviceClientFactory.create("test-device", "LockdownClient-Service-" + WebInspectorTransport.SERVICE_NAME))
                    .thenReturn(service);
            try (LockdownClient client = spy(LockdownClient.connect(initial, device))) {
                doReturn(true).when(client).startHandshake();
                doReturn("17.0").when(client).productVersion();
                doReturn("session").when(client).startSession();
                if (timeout == 0) client.startService(WebInspectorTransport.SERVICE_NAME, "test-device");
                else client.startService(WebInspectorTransport.SERVICE_NAME, "test-device", timeout);
                if (timeout == 0) {
                    verify(initialSocket, never()).setSoTimeout(anyInt());
                    verify(serviceSocket, never()).setSoTimeout(anyInt());
                } else {
                    verify(initialSocket).setSoTimeout(timeout);
                    InOrder order = inOrder(serviceSocket, service, serviceRaw);
                    order.verify(serviceSocket).setSoTimeout(timeout);
                    order.verify(service).connect(7, 1234);
                    order.verify(serviceRaw).enableSSL(any(DeviceSSLSocketFactory.class));
                }
            }
        }
    }

    private Stream stream(InputStream input, ByteArrayOutputStream output) throws IOException {
        Stream raw = mock(Stream.class);
        when(raw.readNBytes(anyInt())).thenAnswer(call -> input.readNBytes(call.getArgument(0, Integer.class)));
        doAnswer(call -> { output.write(call.getArgument(0, byte[].class)); return null; }).when(raw).write(any(byte[].class));
        return raw;
    }

    @Test
    public void writesBinaryFramesAndBlankTlsNudgesAsAtomicPairs() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Stream raw = stream(InputStream.nullInputStream(), output);
        LockdownStream lockdown = new LockdownStream(raw);
        try (WebInspectorTransport transport = new WebInspectorTransport.PlistTransport(lockdown, lockdown);
             ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<?>[] writers = new Future<?>[2];
            for (int i = 0; i < writers.length; i++) {
                writers[i] = workers.submit(() -> {
                    for (int n = 0; n < 5; n++) {
                        NSDictionary message = new NSDictionary();
                        message.put("__selector", "_rpc_forwardSocketData:");
                        try { transport.send(message); }
                        catch (IOException error) { throw new UncheckedIOException(error); }
                    }
                });
            }
            for (Future<?> writer : writers) writer.get(2, TimeUnit.SECONDS);
            DataInputStream bytes = new DataInputStream(new ByteArrayInputStream(output.toByteArray()));
            for (int i = 0; i < 10; i++) {
                byte[] frame = bytes.readNBytes(bytes.readInt());
                assertEquals(new String(frame, 0, 8, java.nio.charset.StandardCharsets.US_ASCII), "bplist00");
                assertTrue(PropertyListParser.parse(frame) instanceof NSDictionary);
                assertEquals(((NSString) PropertyListParser.parse(bytes.readNBytes(bytes.readInt()))).getContent(), " ");
            }
            assertEquals(bytes.available(), 0);
        }
        verify(raw).close();
    }

    @DataProvider public Object[][] invalidFrames() throws IOException {
        return new Object[][] {
                {new byte[]{0, 0}}, {ByteBuffer.allocate(4).putInt(-1).array()},
                {ByteBuffer.allocate(4).putInt(0).array()},
                {ByteBuffer.allocate(4).putInt(WebInspectorTransport.MAX_FRAME_BYTES + 1).array()},
                {new byte[]{0, 0, 0, 8, 1, 2}},
                {frame(BinaryPropertyListWriter.writeToArray(new NSString("not a dictionary")))},
                {frame(new byte[]{1, 2, 3})}
        };
    }

    @Test(dataProvider = "invalidFrames")
    public void rejectsTruncatedOversizedAndNonDictionaryFrames(byte[] bytes) throws Exception {
        LockdownStream lockdown = new LockdownStream(stream(new ByteArrayInputStream(bytes), new ByteArrayOutputStream()));
        try (WebInspectorTransport transport = new WebInspectorTransport.PlistTransport(lockdown, lockdown)) {
            expectThrows(IOException.class, transport::receive);
        }
    }

    @Test
    public void readsFragmentedPlistAndCloseInterruptsBlockedRead() throws Exception {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("__selector", "_rpc_reportCurrentState:");
        byte[] bytes = frame(BinaryPropertyListWriter.writeToArray(dictionary));
        InputStream fragmented = new ByteArrayInputStream(bytes) {
            @Override public synchronized int read(byte[] b, int offset, int length) {
                return super.read(b, offset, Math.min(1, length));
            }
        };
        LockdownStream lockdown = new LockdownStream(stream(fragmented, new ByteArrayOutputStream()));
        try (WebInspectorTransport transport = new WebInspectorTransport.PlistTransport(lockdown, lockdown)) {
            assertEquals(transport.receive(), dictionary);
        }
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
             Stream raw = new Stream("127.0.0.1", server.getLocalPort(), "inspector-close-test");
             Socket peer = server.accept();
             ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor()) {
            LockdownStream live = new LockdownStream(raw);
            try (WebInspectorTransport transport = new WebInspectorTransport.PlistTransport(live, live)) {
                Future<NSDictionary> reading = workers.submit(transport::receive);
                transport.close();
                assertTrue(expectThrows(ExecutionException.class, () -> reading.get(1, TimeUnit.SECONDS)).getCause() instanceof IOException);
                expectThrows(IOException.class, () -> transport.send(dictionary));
            }
        }
    }

    private static byte[] frame(byte[] bytes) {
        return ByteBuffer.allocate(4 + bytes.length).putInt(bytes.length).put(bytes).array();
    }
}
