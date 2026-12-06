package com.xiao.ios.remote.services;

import com.xiao.ios.remote.RemoteXPCConnection;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;


/*
    when using this server the RSD device is still not trusted

 */
public class RemoteService implements Closeable {

    private static final Logger logger = LoggerFactory.getLogger(RemoteService.class);
    private String serverName;
    protected RemoteServiceDiscoveryService rsd;
    public RemoteXPCConnection service;
    protected String deviceId;
    protected RsdDevice rsdDevice;

    public RemoteService(String serverName,RemoteServiceDiscoveryService rsd) throws IOException {
        this.serverName = serverName;
        this.rsd = rsd;
        connect();
    }


    public void connect() throws IOException {
        // create new xpcconnection
        this.service = rsd.startRemoteService(serverName);
        service.connect();
        logger.debug("============= connected new XPCConnection!");
    }


    @Override
    public void close() throws IOException {
        this.rsd = null; // we should not close rsd
        service.close();
    }
}
