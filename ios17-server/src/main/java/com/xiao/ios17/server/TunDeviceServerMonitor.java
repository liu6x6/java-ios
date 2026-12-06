package com.xiao.ios17.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class TunDeviceServerMonitor {
    private final TunDeviceServerSocket server;
    private final ScheduledExecutorService scheduler;
    private static final Logger logger = LoggerFactory.getLogger(TunDeviceServerMonitor.class);

    public TunDeviceServerMonitor(TunDeviceServerSocket server) {
        this.server = server;
        // 创建单线程的定时任务执行器
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    public void startMonitoring() {
        // 每2秒检查一次
        scheduler.scheduleAtFixedRate(() -> {
            try {
                checkServerStatus();
            } catch (Exception e) {
                logger.error("Monitor check failed", e);
            }
        }, 0, 5, TimeUnit.SECONDS);
    }

    private void checkServerStatus() {
        if (!server.isRunning()) {
            logger.warn("Server is not running");
            return;
        }

        if (server.getServerSocket().isClosed()) {
            logger.warn("Server socket is closed");
            return;
        }
        logger.info("Server is running");
    }

    public void stopMonitoring() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            logger.error("Error during monitor shutdown", e);
        }
    }
}
