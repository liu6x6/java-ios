package com.xiao.ios.remote;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jmdns.JmDNS;
import java.io.IOException;
import java.net.InetAddress;
import java.util.concurrent.TimeUnit;

public record ServiceBrowser(String name, InetAddress inetAddress, RemotedListener remotedListener) {

    private static final Logger logger = LoggerFactory.getLogger("device");
    private static final String BONJOUR_SERVICE_TYPE = "_remoted._tcp.local.";
    private static final int BONJOUR_SERVICE_TIMEOUT = 1;

    public void start() {
        try (JmDNS jmDNS = JmDNS.create(this.inetAddress)) {
            jmDNS.addServiceListener(BONJOUR_SERVICE_TYPE, this.remotedListener);
            TimeUnit.SECONDS.sleep(BONJOUR_SERVICE_TIMEOUT);
        } catch (IOException | InterruptedException e) {
            logger.error("Failed to launch JmDNS service.", e);
            Thread.currentThread().interrupt();
        }
    }
}
