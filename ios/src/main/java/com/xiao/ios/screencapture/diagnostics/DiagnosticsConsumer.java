package com.xiao.ios.screencapture.diagnostics;


import java.io.IOException;
import java.io.Writer;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.coreMedia.CMSampleBuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DiagnosticsConsumer {

    private static Logger logger = LoggerFactory.getLogger(DiagnosticsConsumer.class);
    public static final String CSV_HEADER = "audioSamplesRcv, audioBytesRcv, videoSamplesRcv, videoBytesRcv, heapObjects, alloc\n";

    private final Writer outFileWriter;
    private long audioSamplesRcv;
    private long videoSamplesRcv;
    private long audioBytesRcv;
    private long videoBytesRcv;
    private final ReentrantLock lock = new ReentrantLock();
    private long interval;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    private boolean running = true;

    // Constructor
    public DiagnosticsConsumer(Writer outFileWriter, long interval, TimeUnit timeUnit) {
        this.outFileWriter = outFileWriter;
        this.interval = timeUnit.toMillis(interval);
        startFileWriter();
    }

    private void startFileWriter() {
        try {
            outFileWriter.write(CSV_HEADER);
        } catch (IOException e) {
            e.printStackTrace();
        }

        scheduler.scheduleAtFixedRate(() -> {
            if (!running) {
                logger.error("is stopped!");
                return;
            }

            long audioSamplesRcv, audioBytesRcv, videoSamplesRcv, videoBytesRcv;
            synchronized (lock) {
                audioSamplesRcv = this.audioSamplesRcv;
                audioBytesRcv = this.audioBytesRcv;
                videoSamplesRcv = this.videoSamplesRcv;
                videoBytesRcv = this.videoBytesRcv;
                resetCounters();
            }
            long[] memStats = getMemStats();
            String csvLine = String.format("%d,%d,%d,%d,%d,%d%n",
                    audioSamplesRcv, audioBytesRcv, videoSamplesRcv, videoBytesRcv,
                    memStats[0], memStats[1]);
            try {
                logger.debug("will write file \n {}",csvLine);
                outFileWriter.write(csvLine);
            } catch (IOException e) {
                e.printStackTrace();
                stop();
            }
        }, interval, interval, TimeUnit.MILLISECONDS);
    }

    private void resetCounters() {
        this.audioSamplesRcv = 0;
        this.audioBytesRcv = 0;
        this.videoSamplesRcv = 0;
        this.videoBytesRcv = 0;
    }

    private long[] getMemStats() {
        MemoryUsage heapMemoryUsage = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long heapObjects = heapMemoryUsage.getUsed() / 1024; // Simulate heap objects count
        long alloc = heapMemoryUsage.getCommitted();
        return new long[]{heapObjects, alloc};
    }

    public void consume(CMSampleBuffer buf) {
        synchronized (lock) {
            if (buf.mediaType ==  Constance.MEDIA_TYPE_SOUND) {
                consumeAudio(buf);
            } else {
                consumeVideo(buf);
            }
        }
    }

    private void consumeAudio(CMSampleBuffer buf) {
        audioSamplesRcv++;
        audioBytesRcv += buf.sampleData.length;
    }

    private void consumeVideo(CMSampleBuffer buf) {
        videoSamplesRcv++;
        videoBytesRcv += buf.sampleData.length;
    }

    public void stop() {
        running = false;
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(interval, TimeUnit.MILLISECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
        }
        try {
            outFileWriter.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
