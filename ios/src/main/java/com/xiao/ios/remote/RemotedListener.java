package com.xiao.ios.remote;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jmdns.ServiceEvent;
import javax.jmdns.ServiceInfo;
import javax.jmdns.ServiceListener;
import java.net.Inet6Address;

public class RemotedListener implements ServiceListener {

    private static final Logger logger = LoggerFactory.getLogger("device");
    private String address;

    @Override
    public void serviceAdded(ServiceEvent serviceEvent) { // ignore
    }

    @Override
    public void serviceRemoved(ServiceEvent serviceEvent) { // ignore
    }

    @Override
    public void serviceResolved(ServiceEvent serviceEvent) {
        ServiceInfo serviceInfo = serviceEvent.getInfo();
        if (serviceInfo.getApplication().equals("remoted") && serviceInfo.getName().equals("ncm")) {
            Inet6Address[] addresses = serviceInfo.getInet6Addresses();
            if (addresses.length > 0) {
                this.address = addresses[0].getHostAddress();
                logger.info("Found 1 remoted server address: {}", this.address);
            }
        }
    }

    public String getAddress() {
        return this.address;
    }
}
