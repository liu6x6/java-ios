package com.xiao.ios.remote;

import org.bouncycastle.tls.*;
import org.bouncycastle.tls.crypto.TlsCrypto;

import java.io.IOException;

public class PSKClient extends AbstractTlsClient {

    private static final int[] DEFAULT_CIPHER_SUITES = new int[] { 168 };
    protected TlsPSKIdentity pskIdentity;

    public PSKClient(TlsCrypto tlsCrypto, TlsPSKIdentity identity) {
        super(tlsCrypto);
        this.pskIdentity = identity;
    }

    @Override
    protected ProtocolVersion[] getSupportedVersions() {
        return ProtocolVersion.TLSv12.only();
    }

    @Override
    protected int[] getSupportedCipherSuites() {
        return TlsUtils.getSupportedCipherSuites(this.getCrypto(), DEFAULT_CIPHER_SUITES);
    }

    @Override
    public TlsPSKIdentity getPSKIdentity() {
        return this.pskIdentity;
    }

    public TlsAuthentication getAuthentication() throws IOException {
        throw new TlsFatalAlert((short) 80);
    }
}
