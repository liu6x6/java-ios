package com.xiao.ios.screencapture.diagnostics;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.coreMedia.CMSampleBuffer;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class DiagnosticsConsumerTest {

    private DiagnosticsConsumer diagnosticsConsumer;
    private WriteWaiter writeWaiter;

    @BeforeMethod
    void setUp() {
        writeWaiter = new WriteWaiter(100);
        diagnosticsConsumer = new DiagnosticsConsumer(writeWaiter, 100, TimeUnit.MILLISECONDS);
    }

    @AfterMethod
    void tearDown() {
        diagnosticsConsumer.stop();
    }


    @Test
    public void testConsumer() throws Exception {
        String header = new String(writeWaiter.getWritten());
        Assert.assertEquals(DiagnosticsConsumer.CSV_HEADER, header);

        int audioBytesNum = 35;
        int videoBytesNum = 89;
        byte[] audioBytes = new byte[audioBytesNum];
        byte[] videoBytes = new byte[videoBytesNum];

        CMSampleBuffer audiobuf = new CMSampleBuffer();
        audiobuf.mediaType = Constance.MEDIA_TYPE_SOUND;
        audiobuf.sampleData = audioBytes;

        CMSampleBuffer videobuf = new CMSampleBuffer();
        videobuf.mediaType = Constance.MEDIA_TYPE_VIDEO;
        videobuf.sampleData = videoBytes;


        diagnosticsConsumer.consume(audiobuf);
        diagnosticsConsumer.consume(videobuf);

        String[] result = null;
        int tcount = 0;
        while (true) {
            String data = new String(writeWaiter.getWritten());
            result = data.split(",");
            if ("1".equals(result[0])) {
//                break;
                if (tcount >= 10) {
                    break;
                }
            }
            tcount++;
        }

        Assert.assertEquals("1", result[0]);
        Assert.assertEquals(String.valueOf(audioBytesNum), result[1]);
        Assert.assertEquals("1", result[2]);
        Assert.assertEquals(String.valueOf(videoBytesNum), result[3]);
    }

    public static class WriteWaiter extends java.io.Writer {

        private final BlockingQueue<byte[]> written;

        WriteWaiter(int capacity) {
            this.written = new ArrayBlockingQueue<>(capacity);
        }

        byte[] getWritten() throws InterruptedException {
            return written.poll(1, TimeUnit.SECONDS);
        }

        @Override
        public void write(char[] cbuf, int off, int len) {
            byte[] data = new String(cbuf, off, len).getBytes();
            try {
                written.put(data);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override
        public void flush() {
            // No-op
        }

        @Override
        public void close() {
            // No-op
        }
    }
}
