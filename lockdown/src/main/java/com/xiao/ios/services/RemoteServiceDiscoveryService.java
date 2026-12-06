package com.xiao.ios.services;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xiao.ios.common.LockdownServiceConnection;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import com.xiao.ios.remote.RemoteXPCConnection;
import org.apache.commons.lang.SystemUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class RemoteServiceDiscoveryService implements LockdownServiceProvider  {

    private static final Logger logger = LoggerFactory.getLogger(RemoteServiceDiscoveryService.class);
    private static final int DEFAULT_RSD_PORT = 58783;

    public final String address;
    public final int port;

    private RemoteXPCConnection remoteXPCConnection;
    private JsonObject peerInfo;
    private JsonObject properties;

    public RemoteServiceDiscoveryService(String address, int port) {
        this.address = address;
        this.port = port;
        this.remoteXPCConnection = new RemoteXPCConnection(address, port);
    }

    public JsonObject getPeerInfo() {
        return this.peerInfo;
    }

    private void connectXPC() throws IOException {
        RuntimeException lastFailure = null;
        for (int attempt = 1; attempt <= 10; attempt++) {
            try {
                Thread.sleep(SystemUtils.IS_OS_WINDOWS ? 3000 : 1000);
                this.remoteXPCConnection.connect();
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                this.remoteXPCConnection.close();
                throw new IOException("Interrupted while connecting RSD", e);
            } catch (RuntimeException e) {
                lastFailure = e;
                logger.warn("RSD connection attempt {} failed for {}:{}", attempt, address, port, e);
            }
        }
        this.remoteXPCConnection.close();
        throw new IOException("Cannot connect RSD at " + address + ":" + port, lastFailure);
    }

    public void connect() throws IOException {
        this.connectXPC();

        int remainingTimes = 100;
        while (this.remoteXPCConnection.getPeerInfo().isEmpty()) {
            remainingTimes = remainingTimes - 1;
            if (remainingTimes > 0) {
                sleep();
            } else {
                this.remoteXPCConnection.close();
                throw new IOException("Netty bootstrap connection timeout!");
            }
        }
        Gson gson = new Gson();
        this.peerInfo = gson.toJsonTree(this.remoteXPCConnection.getPeerInfo()).getAsJsonObject();
        this.properties = this.peerInfo.get("Properties").getAsJsonObject();
        if (this.port == DEFAULT_RSD_PORT) {
            logger.info("* Properties deviceUDID: {}", this.getDeviceUDID());
            logger.info("* Properties productVersion: {}", this.getProductVersion());
            logger.info("* Properties productType: {}", this.getProductType());
        }
        this.remoteXPCConnection.clearPeerInfo();
    }

    private void sleep() {
        try {
            TimeUnit.MILLISECONDS.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    // get the server name by port
    public String getServerAddressByPort(int port) throws IOException {
        if (this.peerInfo == null) {
            throw new RemoteServiceConnectionException("peerInfo is null,Failed to get service name by port: " + port);
        }
        try {
            JsonElement jsonElement = this.peerInfo.asMap().get("Services");
            Map<String, JsonElement> services = jsonElement.getAsJsonObject().asMap();
           for (Map.Entry<String,JsonElement> entry : services.entrySet()) {
              Map<String,JsonElement> portMap =  entry.getValue().getAsJsonObject().asMap();
               if (portMap !=null && portMap.get("Port") != null ) {
                  int p =  portMap.get("Port").getAsInt();
                  if (p == port) {
                      return entry.getKey();
                  }
               }
           }

        } catch (Exception e) {
            throw new IOException("Failed to parse JSON object");
        }
        return null;
    }

    public int getServicePort(String name) throws IOException {
        if (this.peerInfo == null) {
            throw new RemoteServiceConnectionException("Failed to get service port of " + name);
        }
        try {
            JsonElement jsonElement = this.peerInfo.asMap().get("Services");
            Map<String, JsonElement> services = jsonElement.getAsJsonObject().asMap();
            Map<String, JsonElement> untrustedServices = services.get(name).getAsJsonObject().asMap();
            return untrustedServices.get("Port").getAsInt();
        } catch (Exception e) {
            throw new IOException("Failed to parse JSON object");
        }
    }

    public RemoteXPCConnection startRemoteService(String serverName) throws IOException {
        // better close XPC?
        // get port from the serverName
        // create new remoteXPCConnection
        int port2 = getServicePort(serverName);
        return new RemoteXPCConnection(address,port2);
    }

    public RemoteXPCConnection getRemoteXPCConnection() {
        return remoteXPCConnection;
    }

    @Override
    public void close() {
        this.remoteXPCConnection.close();
    }

    @Override
    public String getDeviceUDID() {
        return this.properties.asMap().get("UniqueDeviceID").getAsString();
    }

    @Override
    public String getProductType() {
        return this.properties.asMap().get("ProductType").getAsString();
    }

    @Override
    public String getProductVersion() {
        return this.properties.asMap().get("OSVersion").getAsString();
    }

    @Override
    public LockdownServiceConnection startLockdownService(String serviceName) {
        return null;
    }
}