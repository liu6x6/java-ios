package com.xiao.ios.remote;

import com.xiao.ios.lockdown.lockdownService.deviceproxy.CDTunnelPacket;
import org.bouncycastle.tls.*;
import org.bouncycastle.tls.crypto.*;
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCrypto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.Proxy;
import java.net.InetSocketAddress;

public class RemoteTCPConnection implements TunTapInterface {

    private static final Logger logger = LoggerFactory.getLogger(RemoteTCPConnection.class);
    private Socket socket;
    private TlsClientProtocol protocol;
    private InputStream inputStream;
    private OutputStream outputStream;
    private TunTapManager tunTapManager;
    private UserspaceTunnel userspaceTunnel;

    public UserspaceTunnel getUserspaceTunnel() { return userspaceTunnel; }
    private String deviceUDID;

    public RemoteTCPConnection(String deviceUDID,String host, int port, byte[] encryptionKey) throws IOException {
        this.deviceUDID = deviceUDID;
        logger.info("Creating TCP connection to {}:{} with {} on deivce = {}", host, port, encryptionKey,deviceUDID);
        try {
            this.socket = new Socket(Proxy.NO_PROXY);
            this.socket.connect(new InetSocketAddress(host, port), 5000);
            this.socket.setSoTimeout(10000);
            this.protocol = new TlsClientProtocol(socket.getInputStream(), socket.getOutputStream());
            TlsPSKIdentity identity = new BasicTlsPSKIdentity("", encryptionKey);
            TlsCrypto crypto = new BcTlsCrypto();
            PSKClient client = new PSKClient(crypto, identity);
            this.protocol.connect(client);
            this.outputStream = this.protocol.getOutputStream();
            this.inputStream = this.protocol.getInputStream();
        } catch (IOException e) {
            try {
                this.socket.close();
            } catch (IOException closeError) {
                e.addSuppressed(closeError);
            }
            throw new IOException("Cannot establish device tunnel TLS connection to " + host + ":" + port, e);
        }
    }

    public byte[] requestTunnelEstablish(byte[] data) throws IOException {
        this.outputStream.write(data);
        this.outputStream.flush();
        byte[] response = CDTunnelPacket.read(this.inputStream).getBytes();
        this.socket.setSoTimeout(0);
        return response;
    }

    public void write(byte[] data) throws IOException {
        if (this.outputStream != null) {
            this.outputStream.write(data);
            this.outputStream.flush();
        } else {
            throw new IOException("OutputSteam is NULL!");
        }
    }

    public void startTunnel(String mtuAddress, int mtu) throws IOException {
        if (!UserspaceTunnel.mode().equals("kernel")) {
            throw new IOException("The two-argument startTunnel requires kernel mode; userspace requires serverAddress");
        }
        this.tunTapManager = new TunTapManager(mtuAddress, mtu,deviceUDID);
        this.tunTapManager.open(this);
    }

    public void startTunnel(String localAddress, String serverAddress, int mtu) throws IOException {
        if (UserspaceTunnel.isEnabled()) {
            this.userspaceTunnel = new UserspaceTunnel(localAddress, serverAddress, mtu,
                    inputStream, outputStream, socket::close);
        } else {
            startTunnel(localAddress, mtu);
        }
    }

    public void stopTunnel() {
        if (this.userspaceTunnel != null) {
            this.userspaceTunnel.close();
        }
        if (this.tunTapManager != null) {
            this.tunTapManager.close();
        }
        try {
            this.socket.close();
        } catch (IOException e) {
            logger.warn("Cannot close device tunnel socket", e);
        }
        try {
            this.protocol.close();
        } catch (IOException e) {
            logger.warn("Cannot close device tunnel TLS protocol", e);
        }
    }

    @Override
    public InputStream getInputStream() {
        return this.inputStream;
    }

    @Override
    public OutputStream getOutputStream() {
        return this.outputStream;
    }
}
