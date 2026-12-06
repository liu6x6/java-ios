package com.xiao.ios.usbmuxd;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.SimpleDateFormat;
import java.util.*;

public class ResourceTracker {

    private static final Logger logger = LoggerFactory.getLogger(ResourceTracker.class);
    private static final long REPORT_PERIOD_MS = 60 * 1000L;
    private final SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy/MM/dd-HH:mm:ss");

    private static class ResourceTrackerEntry {
        public final String deviceId;
        public final String info;
        public final long timestamp;

        public ResourceTrackerEntry(String deviceId, String info) {
            this.deviceId = deviceId;
            this.info = info;
            this.timestamp = System.currentTimeMillis();
        }
    }

    private static final ResourceTracker instance = new ResourceTracker();

    private final Map<String, List<Long>> entriesPerDevice = new HashMap<>();

    private final Map<Long, ResourceTrackerEntry> entriesPerId = new HashMap<>();

    private long nextTrackerId = 1;

    private long lastReportTimestamp = 0;

    private ResourceTracker() {

    }

    public static ResourceTracker getInstance() {
        return instance;
    }

    public synchronized long checkIn(String deviceId, String info) {
        ResourceTrackerEntry entry = new ResourceTrackerEntry(deviceId, info);
        long entryId = nextTrackerId++;

        entriesPerId.put(entryId, entry);
        List<Long> perDevice = entriesPerDevice.computeIfAbsent(deviceId, k -> new ArrayList<>());
        perDevice.add(entryId);

        return entryId;
    }

    public synchronized void checkOut(long trackerId) {
        ResourceTrackerEntry entry = entriesPerId.get(trackerId);
        if(entry!=null) {
            String deviceId = entry.deviceId;
            entriesPerDevice.get(deviceId).remove(trackerId);
            if(entriesPerDevice.get(deviceId).isEmpty()) {
                entriesPerDevice.remove(deviceId);
            }

            entriesPerId.remove(trackerId);
            printReport();
        }
    }

    private void printReport() {
        long now = System.currentTimeMillis();
        if(now - lastReportTimestamp > REPORT_PERIOD_MS) {
            int total = 0;
            logger.info("##### iOS connections report ####");
            for(Map.Entry<String, List<Long>> e : entriesPerDevice.entrySet()) {
                logger.info("#  + Device {} ({} connections)", e.getKey(), e.getValue().size());
                for(Long entryId : e.getValue()) {
                    ResourceTrackerEntry entry = entriesPerId.get(entryId);
                    if(entry!=null) {
                        Date date = new Date(entry.timestamp);
                        String dateFormatted = simpleDateFormat.format(date);
                        logger.info("#    - [{}] {}", dateFormatted, entry.info);
                        total++;
                    }
                }
            }
            logger.info("# TOTAL = {}", total);
            logger.info("##################################");
            lastReportTimestamp = now;
        }
    }
}
