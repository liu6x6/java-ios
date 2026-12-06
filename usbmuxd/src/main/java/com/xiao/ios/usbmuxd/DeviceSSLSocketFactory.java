package com.xiao.ios.usbmuxd;

import org.bouncycastle.crypto.params.*;
import org.bouncycastle.crypto.util.*;
import org.bouncycastle.openssl.*;
import org.bouncycastle.tls.Certificate;
import org.bouncycastle.tls.*;
import org.bouncycastle.tls.crypto.*;
import org.bouncycastle.tls.crypto.impl.bc.*;

import java.io.*;
import java.net.Socket;
import java.security.SecureRandom;
import java.util.Vector;

public class DeviceSSLSocketFactory {
    private static final BcTlsCrypto crypto = new BcTlsCrypto(new SecureRandom());
    private final BcTlsCertificate certificate;
    private final AsymmetricKeyParameter privateKey;


    public DeviceSSLSocketFactory(byte[] hostCertificateBytes, byte[] privateKeyBytes) throws IOException {
        final BcTlsCertificate certificate = new BcTlsCertificate(crypto, extractFromPem(hostCertificateBytes));
        final AsymmetricKeyParameter privateKey = PrivateKeyFactory.createKey(extractFromPem(privateKeyBytes));

        this.certificate = certificate;
        this.privateKey = privateKey;
    }

    public DeviceSSLSocketFactory(BcTlsCertificate certificate, AsymmetricKeyParameter privateKey) {
        this.certificate = certificate;
        this.privateKey = privateKey;
    }

    private static byte[] extractFromPem(byte[] b) throws IOException {
        return new PEMParser(new InputStreamReader(new ByteArrayInputStream(b))).readPemObject().getContent();
    }

    public TlsClientProtocol createSocket(Socket socket) throws IOException {
        TlsClientProtocol tlsClientProtocol = new TlsClientProtocol(socket.getInputStream(), socket.getOutputStream());
        tlsClientProtocol.connect(new DefaultTlsClient(crypto) {
            public TlsAuthentication getAuthentication() throws IOException {
                return new TlsAuthentication() {
                    @Override
                    public void notifyServerCertificate(TlsServerCertificate tlsServerCertificate) { // init method
                    }

                    @Override
                    public TlsCredentials getClientCredentials(CertificateRequest certificateRequest) throws IOException {
                        SignatureAndHashAlgorithm signatureAlgorithm = null;
                        for (SignatureAndHashAlgorithm algo : (Vector<SignatureAndHashAlgorithm>) certificateRequest.getSupportedSignatureAlgorithms()) {
                            if (certificate.supportsSignatureAlgorithm(algo.getSignature())) {
                                signatureAlgorithm = algo;
                            }
                        }

                        TlsCryptoParameters encryptionParams = new TlsCryptoParameters(context);
                        return new BcDefaultTlsCredentialedSigner(
                                encryptionParams,
                                crypto,
                                privateKey,
                                new Certificate(new TlsCertificate[]{certificate}),
                                signatureAlgorithm);
                    }
                };
            }
        });

        return tlsClientProtocol;
    }

    public TlsClientProtocol createStream(InputStream inputStream,OutputStream outputStream) throws IOException {
        TlsClientProtocol tlsClientProtocol = new TlsClientProtocol(inputStream, outputStream);
        tlsClientProtocol.connect(new DefaultTlsClient(crypto) {
            public TlsAuthentication getAuthentication() throws IOException {
                return new TlsAuthentication() {
                    @Override
                    public void notifyServerCertificate(TlsServerCertificate tlsServerCertificate) { // init method
                    }

                    @Override
                    public TlsCredentials getClientCredentials(CertificateRequest certificateRequest) throws IOException {
                        SignatureAndHashAlgorithm signatureAlgorithm = null;
                        for (SignatureAndHashAlgorithm algo : (Vector<SignatureAndHashAlgorithm>) certificateRequest.getSupportedSignatureAlgorithms()) {
                            if (certificate.supportsSignatureAlgorithm(algo.getSignature())) {
                                signatureAlgorithm = algo;
                            }
                        }

                        TlsCryptoParameters encryptionParams = new TlsCryptoParameters(context);
                        return new BcDefaultTlsCredentialedSigner(
                                encryptionParams,
                                crypto,
                                privateKey,
                                new Certificate(new TlsCertificate[]{certificate}),
                                signatureAlgorithm);
                    }
                };
            }
        });

        return tlsClientProtocol;
    }
}
