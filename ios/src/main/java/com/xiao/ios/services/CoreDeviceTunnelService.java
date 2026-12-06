package com.xiao.ios.services;

import com.github.glusk.caesar.Bytes;
import com.github.glusk.caesar.PlainText;
import com.github.glusk.caesar.hashing.Hash;
import com.github.glusk.caesar.hashing.ImmutableMessageDigest;
import com.github.glusk.srp6_variables.*;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.common.PairRecords;
import com.xiao.ios.lockdown.lockdownService.deviceproxy.CDTunnelPacket;
import com.xiao.ios.lockdown.lockdownService.deviceproxy.CDTunnelPacketClientParameters;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.TunDeviceException;
import com.xiao.ios.exceptions.UnexpectedXPCResponseException;
import com.xiao.ios.common.OPack;
import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.remote.PairingData.PairingDataComponentTLVBuf;
import com.xiao.ios.remote.PairingData.PairingDataComponentType;
import com.xiao.ios.remote.RemoteTCPConnection;
import com.xiao.ios.remote.RemoteXPCConnection;
import com.xiao.ios.remote.UserspaceTunnel;
import com.xiao.ios.remote.TunnelPacket.TunnelPacketBuf;
import com.xiao.ios.tools.DeviceLockdownTunnel;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.crypto.AsymmetricCipherKeyPair;
import org.bouncycastle.crypto.CipherParameters;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.crypto.agreement.X25519Agreement;

import org.bouncycastle.crypto.params.AEADParameters;
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters;
import org.bouncycastle.crypto.params.HKDFParameters;
import org.bouncycastle.crypto.params.KeyParameter;
import org.bouncycastle.crypto.params.X25519KeyGenerationParameters;
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters;
import org.bouncycastle.crypto.params.X25519PublicKeyParameters;
import org.bouncycastle.tls.crypto.SRP6StandardGroups;
import org.bouncycastle.crypto.digests.SHA512Digest;
import org.bouncycastle.crypto.generators.HKDFBytesGenerator;
import org.bouncycastle.crypto.generators.X25519KeyPairGenerator;
import org.bouncycastle.crypto.modes.ChaCha20Poly1305;
import org.bouncycastle.crypto.signers.Ed25519Signer;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import java.io.*;
import java.security.*;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.security.spec.*;
import java.util.*;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

public class CoreDeviceTunnelService implements Closeable {

    private static final Logger logger = LoggerFactory.getLogger(CoreDeviceTunnelService.class);

    private static final String KEY_FOLDER = "._iOS";
    private static final String PLATFORM_NODE = "Connector";
    public static final String SERVICE_NAME = "com.apple.internal.dt.coredevice.untrusted.tunnelservice";

    private static final BigInteger DEFAULT_PUBLIC_EXPONENT = BigInteger.valueOf(65537);
    private static final String DEFAULT_KEY_INSTANCE = "RSA";
    private static final int DEFAULT_KEY_SIZE = 2048;
    private static final int WIRE_PROTOCOL_VERSION = 19;
    private static final long REQUESTED_TCP_MTU = 16000;

    private static final String DATA = "data";
    private static final String KIND = "kind";
    private static final String VALUE = "value";
    private static final String EVENT = "event";
    private static final String REQUEST = "request";
    private static final String MESSAGE = "message";
    private static final String SENDING_HOST = "sendingHost";
    private static final String SETUP_MANUAL_PAIRING = "setupManualPairing";
    private static final String VERIFY_MANUAL_PAIRING = "verifyManualPairing";
    private static final String START_NEW_SESSION = "startNewSession";
    private static final String CREATE_LISTENER = "createListener";

    private final String address;
    private final int tunnelServicePort;
    private long sequenceNumber = 0L;
    private long encryptedSequenceNumber = 0L;
    private X25519PrivateKeyParameters x25519PrivateKey;
    private Ed25519PrivateKeyParameters ed25519PrivateKey;
    private final String identifier;
    private String deviceUDID;
    private JsonObject peerDeviceInfo;
    private byte[] encryptionKey;
    private byte[] signature;
    private String remoteUnlockHostKey;
    private final ChaCha20Poly1305 clientCipher = new ChaCha20Poly1305();
    private final ChaCha20Poly1305 serverCipher = new ChaCha20Poly1305();
    private byte[] clientDerivedKey;
    private byte[] serverDerivedKey;
    private RemoteXPCConnection remoteXPCConnection;
    private RemoteTCPConnection remoteTCPConnection;

    private SRP6IntegerVariable intA;
    private Bytes byteM1;
    private Bytes byteM2;

    public CoreDeviceTunnelService() {
        logger.info("Create new CoreDeviceTunnelService.");
        this.address = "";
        this.tunnelServicePort = 0;
        this.identifier = PairRecords.generateHostId(PLATFORM_NODE);
    }

    public CoreDeviceTunnelService(String address, int tunnelServicePort) {
        logger.info("Create new CoreDeviceTunnelService with {}:{}", address, tunnelServicePort);
        this.address = address;
        this.tunnelServicePort = tunnelServicePort;
        this.identifier = PairRecords.generateHostId(PLATFORM_NODE);
        this.remoteXPCConnection = new RemoteXPCConnection(address, tunnelServicePort);
        generateX25519KeyPair();
    }

    private void generateX25519KeyPair() {
        X25519KeyPairGenerator generator = new X25519KeyPairGenerator();
        generator.init(new X25519KeyGenerationParameters(new SecureRandom()));
        AsymmetricCipherKeyPair keyPair = generator.generateKeyPair();
        this.x25519PrivateKey = (X25519PrivateKeyParameters) keyPair.getPrivate();
    }

    public void connect() throws InterruptedException {
        logger.info("Connecting CoreDeviceTunnelService {}:{}", this.address, this.tunnelServicePort);
        this.remoteXPCConnection.connect();
        while (this.remoteXPCConnection.getPeerInfo() == null || this.remoteXPCConnection.getPeerInfo().isEmpty() ) {
            TimeUnit.MILLISECONDS.sleep(100);
        }
        assert Objects.equals(remoteXPCConnection.getPeerInfo().get("ServiceVersion").toString(), "2");
    }

    public void disconnect() {
        logger.info("Closing CoreDeviceTunnelService {}:{}", this.address, this.tunnelServicePort);
        this.remoteXPCConnection.close();
    }

    public boolean executePairingFlow() throws InterruptedException, IOException, UnexpectedXPCResponseException, NoSuchAlgorithmException, XPCException {
        attemptPairVerify();
        loadPairedRecord();
        if (!validatePairing()) {
            pair();
            return false;
        }
        initClientServerMainEncryptionKeys();
        return true;
    }

    public InetSocketAddress startTunnel() throws XPCException, IOException, InterruptedException {
        logger.info("{} [iOS] Starting tunnel ......", this.deviceUDID);
        prepareTCPTunnel();
        return requestTCPTunnelData();
    }

    public InetSocketAddress startLockdownTunnel(String deviceUDID) throws IOException, LockdownException, DeviceScreenLockException {
        this.deviceUDID = deviceUDID;
        logger.info("{} [iOS] Starting lockdown tunnel ......", this.deviceUDID);
        return requestLockdownTunnelData(deviceUDID);

    }

    private void prepareTCPTunnel() throws XPCException, InterruptedException, IOException {
        long port = createTCPListener();
        String tcpAddress = this.remoteXPCConnection.host;
        this.disconnect();
        this.remoteTCPConnection = new RemoteTCPConnection(this.deviceUDID, tcpAddress, (int) port, this.encryptionKey);
    }

    private DeviceLockdownTunnel lockdownTunnel;
    // get Lockdown Port
    // only support >= iOS 17.4
    private InetSocketAddress requestLockdownTunnelData(String deviceUDID) throws IOException, LockdownException, DeviceScreenLockException {
        this.lockdownTunnel = new DeviceLockdownTunnel(deviceUDID);

        CDTunnelPacket packet = lockdownTunnel.readServerAddressPacket();
        CDTunnelPacketClientParameters clientParameters = packet.getClientParameters();

        String serverAddress = packet.getServerAddress();
        int serverRSDPort = packet.getServerRSDPort();

        String tunAddress = clientParameters.getAddress();
        int mtu = clientParameters.getMtu();
        logger.info("*** Device: {} Lockdown RSD: {} {}", deviceUDID, serverAddress, serverRSDPort);
        InetSocketAddress tunnelServerAddress = new InetSocketAddress(serverAddress, serverRSDPort);
        try {
            this.lockdownTunnel.startTunnel(tunAddress, serverAddress, mtu);
        } catch (IOException | RuntimeException e) {
            this.lockdownTunnel.stopTunnel();
            throw new IOException("Failed to start lockdown tunnel networking", e);
        }
        return tunnelServerAddress;

    }

    private InetSocketAddress requestTCPTunnelData() throws IOException {
        Gson gson = new Gson();
        Map<String, ?> requestMap = Map.of("type", "clientHandshakeRequest", "mtu", REQUESTED_TCP_MTU);
        String requestJsonString = gson.toJson(requestMap);
        byte[] requestBytes = TunnelPacketBuf.build(requestJsonString.getBytes());
        byte[] responseData = this.remoteTCPConnection.requestTunnelEstablish(requestBytes);
        byte[] responseBytes = TunnelPacketBuf.parse(responseData);

        String responseJsonString = new String(responseBytes, StandardCharsets.UTF_8);
        JsonObject responseJsonObject = gson.fromJson(responseJsonString, JsonElement.class).getAsJsonObject();

        String serverAddress = responseJsonObject.get("serverAddress").getAsString();
        int serverRSDPort = responseJsonObject.get("serverRSDPort").getAsInt();

        String tunAddress = responseJsonObject.get("clientParameters").getAsJsonObject().get("address").getAsString();
        int mtu = responseJsonObject.get("clientParameters").getAsJsonObject().get("mtu").getAsInt();
        logger.info("*** Device: {} TCP RSD: {} {}", this.deviceUDID, serverAddress, serverRSDPort);
        InetSocketAddress tunnelServerAddress = new InetSocketAddress(serverAddress, serverRSDPort);
        try {
            this.remoteTCPConnection.startTunnel(tunAddress, serverAddress, mtu);
        } catch (IOException | RuntimeException e) {
            this.remoteTCPConnection.stopTunnel();
            throw new IOException("Failed to start TCP tunnel networking", e);
        }
        return tunnelServerAddress;
    }

    public void startTCPTunDeviceTunnel(String tunAddress, int mtu) throws TunDeviceException {
        try {
            this.remoteTCPConnection.startTunnel(tunAddress, mtu);
            logger.info("{} [iOS] TunDevice created through trusted tunnel.", this.deviceUDID);
        } catch (IOException e) {
            this.remoteTCPConnection.stopTunnel();
            throw new TunDeviceException("Failed to open TunDevice.");
        }
    }

    public void startLockdownTunDeviceTunnel(String tunAddress, int mtu) throws TunDeviceException {
        try {
            this.lockdownTunnel.startTunnel(tunAddress, mtu);
            logger.info("{} [iOS] TunDevice created through lockdown tunnel.", this.deviceUDID);
        } catch (IOException e) {
            this.lockdownTunnel.stopTunnel();
            throw new TunDeviceException("Failed to open TunDevice.");
        }
    }

    public static KeyPair generateKeyPair() throws InvalidAlgorithmParameterException, NoSuchAlgorithmException {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance(DEFAULT_KEY_INSTANCE);
        RSAKeyGenParameterSpec spec = new RSAKeyGenParameterSpec(DEFAULT_KEY_SIZE, DEFAULT_PUBLIC_EXPONENT);
        keyGen.initialize(spec);
        return keyGen.genKeyPair();
    }

    public static X509Certificate generateCertificate(KeyPair keyPair) throws OperatorCreationException, CertificateException {
        X500Name owner = new X500Name("CN=Device");
        JcaX509v3CertificateBuilder certificateBuilder = new JcaX509v3CertificateBuilder(
                owner,
                BigInteger.valueOf(1),
                new Date(System.currentTimeMillis() - 60L * 1000),
                new Date(System.currentTimeMillis() + 60L * 1000 * 60 * 24 * 365),
                owner,
                keyPair.getPublic()
        );

        ContentSigner contentSigner = new JcaContentSignerBuilder("SHA256WithRSAEncryption").build(keyPair.getPrivate());
        X509CertificateHolder certificateHolder = certificateBuilder.build(contentSigner);
        return new JcaX509CertificateConverter().setProvider(new BouncyCastleProvider()).getCertificate(certificateHolder);
    }

    public long createQUICListener(KeyPair keyPair) throws XPCException, InterruptedException {
        byte[] encodedKey = Base64.getEncoder().encode(keyPair.getPublic().getEncoded());
        Map<String, Object> mapping = Map.of(
                REQUEST, Map.of(
                        "_0", Map.of(
                                CREATE_LISTENER, Map.of(
                                        "key", new String(encodedKey, StandardCharsets.UTF_8),
                                        "transportProtocolType", "quic"
                                )
                        )
                )
        );
        Map<String, JsonElement> response = sendReceiveEncryptionRequest(mapping);
        return response.get(CREATE_LISTENER).getAsJsonObject()
                .get("port").getAsLong();
    }

    public long createTCPListener() throws XPCException, InterruptedException {
        byte[] encodedKey = Base64.getEncoder().encode(this.encryptionKey);
        Map<String, Object> mapping = Map.of(
                REQUEST, Map.of(
                        "_0", Map.of(
                                CREATE_LISTENER, Map.of(
                                        "key", new String(encodedKey, StandardCharsets.UTF_8),
                                        "transportProtocolType", "tcp"
                                )
                        )
                )
        );
        Map<String, JsonElement> response = sendReceiveEncryptionRequest(mapping);
        return response.get(CREATE_LISTENER).getAsJsonObject()
                .get("port").getAsLong();
    }

    private String getKeyPath() {
        var keyPath = IosDeviceManager.shareInstance().getConfPath() + File.separator + KEY_FOLDER;
        var f = new File(keyPath);
        if (!f.exists() && f.mkdir()) {
            return keyPath + File.separator;
        }
        return "";
    }

    private void savePairedRecord() {
        this.deviceUDID = this.peerDeviceInfo.get("identifier").getAsString();
        try (FileOutputStream fileOutputStream = new FileOutputStream(getKeyPath() + this.deviceUDID + ".ed25519")) {
            fileOutputStream.write(this.ed25519PrivateKey.getEncoded());
        } catch (IOException e) {
            logger.error("Failed to save private key for device {}", this.deviceUDID, e);
        }
    }

    private void loadPairedRecord() {
        this.deviceUDID = this.peerDeviceInfo.get("identifier").getAsString();
        File file = new File(getKeyPath() + this.deviceUDID + ".ed25519");
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream((int) file.length());
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(file))) {
            int size = 1024;
            byte[] buffer = new byte[size];
            int length;
            while ((length = bufferedInputStream.read(buffer, 0 , size)) != -1) {
                byteArrayOutputStream.write(buffer, 0, length);
            }
            this.ed25519PrivateKey = new Ed25519PrivateKeyParameters(byteArrayOutputStream.toByteArray(), 0);
        } catch (IOException e) {
            logger.info("{} [iOS] Private key doesn't exist, requesting ......", this.deviceUDID);
        }
    }

    private void attemptPairVerify() throws InterruptedException, XPCException {
        Map<String, ?> requestMap = Map.of(
                "hostOptions", Map.of("attemptPairVerify", true),
                "wireProtocolVersion", WIRE_PROTOCOL_VERSION
        );
        Map<String, JsonElement> response = sendReceiveHandshake(requestMap);
        assert response.get("deviceOptions").getAsJsonObject()
                        .get("allowsIncomingTunnelConnections").getAsBoolean();
        this.peerDeviceInfo = response.get("peerDeviceInfo").getAsJsonObject();
    }

    private boolean validatePairing() throws IOException, InterruptedException, XPCException {
        byte[] publicKey = this.x25519PrivateKey.generatePublicKey().getEncoded();

        List<Map<String, Object>> dataList = new ArrayList<>();
        dataList.add(Map.of("type", PairingDataComponentType.STATE, "data", new byte[]{ 0x01 }));
        dataList.add(Map.of("type", PairingDataComponentType.PUBLIC_KEY, "data", publicKey));
        byte[] tlv = PairingDataComponentTLVBuf.build(dataList);

        Map<String, Object> pairingData = Map.of(
                DATA, tlv,
                KIND, VERIFY_MANUAL_PAIRING,
                START_NEW_SESSION, true
        );
        byte[] responseBytes = sendReceivePairingData(pairingData);
        Map<Object, byte[]> responseTLV = PairingDataComponentTLVBuf.parse(responseBytes);

        if (responseTLV.containsKey(PairingDataComponentType.ERROR.value)) {
            sendPairVerifyFailed();
            return false;
        }

        X25519PublicKeyParameters peerPublicKey = new X25519PublicKeyParameters(responseTLV.get(PairingDataComponentType.PUBLIC_KEY.value), 0);
        X25519Agreement x25519Agreement = new X25519Agreement();
        x25519Agreement.init(this.x25519PrivateKey);
        this.encryptionKey = new byte[x25519Agreement.getAgreementSize()];
        x25519Agreement.calculateAgreement(peerPublicKey, this.encryptionKey, 0);

        byte[] derivedKey = generateDerivedKeyViaHKDF("Pair-Verify-Encrypt-Salt", "Pair-Verify-Encrypt-Info");

        /*
            Validate pairing data again
         */

        if (this.ed25519PrivateKey == null) {
            this.ed25519PrivateKey = new Ed25519PrivateKeyParameters(new byte[32], 0);
        }

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        buffer.write("".getBytes());
        buffer.write(this.x25519PrivateKey.generatePublicKey().getEncoded());
        buffer.write(this.identifier.getBytes());
        buffer.write(peerPublicKey.getEncoded());

        Ed25519Signer ed25519Signer = new Ed25519Signer();
        ed25519Signer.init(true, this.ed25519PrivateKey);
        ed25519Signer.update(buffer.toByteArray(), 0, buffer.size());
        this.signature = ed25519Signer.generateSignature();

        dataList = new ArrayList<>();
        dataList.add(Map.of("type", PairingDataComponentType.IDENTIFIER, "data", this.identifier.getBytes()));
        dataList.add(Map.of("type", PairingDataComponentType.SIGNATURE, "data", this.signature));
        tlv = PairingDataComponentTLVBuf.build(dataList);

        ByteArrayOutputStream nonce = new ByteArrayOutputStream();
        nonce.write(new byte[]{ 0x00, 0x00, 0x00, 0x00 });
        nonce.write("PV-Msg03".getBytes());

        byte[] encryptedBytes = encryptBytesViaCipher(new ChaCha20Poly1305(), derivedKey, tlv, nonce.toByteArray(), "".getBytes());

        dataList = new ArrayList<>();
        dataList.add(Map.of("type", PairingDataComponentType.STATE, "data", new byte[]{ 0x03 }));
        dataList.add(Map.of("type", PairingDataComponentType.ENCRYPTED_DATA, "data", encryptedBytes));
        tlv = PairingDataComponentTLVBuf.build(dataList);

        pairingData = Map.of(
                DATA, tlv,
                KIND, VERIFY_MANUAL_PAIRING,
                START_NEW_SESSION, false
        );
        responseBytes = sendReceivePairingData(pairingData);
        responseTLV = PairingDataComponentTLVBuf.parse(responseBytes);

        if (responseTLV.containsKey(PairingDataComponentType.ERROR.value)) {
            sendPairVerifyFailed();
            return false;
        }
        return true;
    }

    private void sendPairVerifyFailed() throws XPCException {
        Map<String, ?> requestMap = Map.of(
                EVENT, Map.of(
                        "_0", Map.of("pairVerifyFailed", Map.of())
                )
        );
        sendPlainRequest(requestMap, false);
    }

    private void pair() throws UnexpectedXPCResponseException, IOException, NoSuchAlgorithmException, XPCException, InterruptedException {
        Map<String, byte[]> pairConsentResult = requestPairConsent();
        initSrpContext(pairConsentResult);

        verifyProof();
        savePairedRecordOnPeer();
        initClientServerMainEncryptionKeys();
        createRemoteUnlock();
        if (this.remoteUnlockHostKey != null) {
            savePairedRecord();
        }
    }

    private Map<String, byte[]> requestPairConsent() throws IOException, UnexpectedXPCResponseException, InterruptedException, XPCException {
        List<Map<String, Object>> dataList = new ArrayList<>();
        dataList.add(Map.of("type", PairingDataComponentType.METHOD, "data", new byte[]{ 0x00 }));
        dataList.add(Map.of("type", PairingDataComponentType.STATE, "data", new byte[]{ 0x01 }));
        byte[] tlv = PairingDataComponentTLVBuf.build(dataList);

        Map<String, Object> pairingData = Map.of(
                DATA, tlv,
                KIND, SETUP_MANUAL_PAIRING,
                SENDING_HOST, PLATFORM_NODE,
                START_NEW_SESSION, true
        );
        byte[] responseTLV = sendReceivePairingData(pairingData);
        Map<Object, byte[]> tlvBytes = PairingDataComponentTLVBuf.parse(responseTLV);
        Map<String, byte[]> finalReturn = new HashMap<>();
        if (tlvBytes.get(PairingDataComponentType.ERROR.value) != null) {
            throw new UnexpectedXPCResponseException("Failed to request PublicKey");
        }
        finalReturn.put("publicKey", tlvBytes.get(PairingDataComponentType.PUBLIC_KEY.value));
        finalReturn.put("salt", tlvBytes.get(PairingDataComponentType.SALT.value));
        return finalReturn;
    }

    private void initSrpContext(Map<String, byte[]> pairConsentResult) throws NoSuchAlgorithmException {
        byte[] serverPublicKeyBytes = pairConsentResult.get("publicKey");
        byte[] saltBytes = pairConsentResult.get("salt");

        SRP6IntegerVariable intN = new SRP6CustomIntegerVariable(SRP6StandardGroups.rfc5054_3072.getN());
        SRP6IntegerVariable g = new SRP6CustomIntegerVariable(BigInteger.valueOf(5));

        SecureRandom rng = new SecureRandom();
        ImmutableMessageDigest imd = new ImmutableMessageDigest(MessageDigest.getInstance("SHA-512"));

        ByteOrder byteOrder = ByteOrder.BIG_ENDIAN;
        Bytes identify = new PlainText("Pair-Setup");
        Bytes passcode = new PlainText("000000");
        Bytes s = Bytes.wrapped(saltBytes);

        SRP6IntegerVariable intB = new SRP6CustomIntegerVariable(new BigInteger(serverPublicKeyBytes));
        SRP6IntegerVariable x = new SRP6PrivateKey(imd, s, identify, passcode, byteOrder);
        SRP6IntegerVariable a = new SRP6RandomEphemeral(rng, intN);
        this.intA = new SRP6ClientPublicKey(intN, g, a);
        SRP6IntegerVariable u = new SRP6ScramblingParameter(imd, this.intA, intB, intN, byteOrder);
        SRP6IntegerVariable k = new SRP6Multiplier(imd, intN, g, byteOrder); //python should be 6a
        SRP6IntegerVariable intS = new SRP6ClientSharedSecret(intN, g, k, intB, x, u, a);
        Bytes byteK =  Bytes.wrapped(new Hash(imd,intS.bytes(byteOrder)).asArray());

        this.byteM1 = new SRP6ClientSessionProof(imd, intN, g, identify, s, this.intA, intB, byteK, byteOrder);
        this.byteM2 = new SRP6ServerSessionProof(imd, intN, this.intA, this.byteM1, byteK, byteOrder);
        this.encryptionKey = byteK.asArray();
    }

    private void verifyProof() throws UnexpectedXPCResponseException, IOException, InterruptedException, XPCException {
        ByteOrder byteOrder = ByteOrder.BIG_ENDIAN;
        byte[] clientPublic = this.intA.bytes(byteOrder).asArray();
        byte[] clientSessionKeyProof = this.byteM1.asArray();

        if (clientPublic.length > 384 && clientPublic[0] == 0) {
            clientPublic = Arrays.copyOfRange(clientPublic, 1, clientPublic.length);
        }

        if (clientSessionKeyProof.length > 64 && clientSessionKeyProof[0] == 0) {
            clientSessionKeyProof = Arrays.copyOfRange(clientSessionKeyProof, 1, clientSessionKeyProof.length);
        }

        List<Map<String, Object>> dataList = new ArrayList<>();
        dataList.add(Map.of("type", PairingDataComponentType.STATE, "data", new byte[]{ 0x03 }));
        dataList.add(Map.of("type", PairingDataComponentType.PUBLIC_KEY, "data", Arrays.copyOfRange(clientPublic, 0, 255)));
        dataList.add(Map.of("type", PairingDataComponentType.PUBLIC_KEY, "data", Arrays.copyOfRange(clientPublic, 255, clientPublic.length)));
        dataList.add(Map.of("type", PairingDataComponentType.PROOF, "data", clientSessionKeyProof));
        byte[] tlv = PairingDataComponentTLVBuf.build(dataList);

        Map<String, Object> pairingData = Map.of(
                DATA, tlv,
                KIND, SETUP_MANUAL_PAIRING,
                SENDING_HOST, PLATFORM_NODE,
                START_NEW_SESSION, false
        );
        byte[] responseTLV = sendReceivePairingData(pairingData);
        Map<Object, byte[]> tlvBytes = PairingDataComponentTLVBuf.parse(responseTLV);
        if (tlvBytes.get(PairingDataComponentType.PROOF.value) != null) {
            BigInteger serverM2 = new BigInteger(1, tlvBytes.get(PairingDataComponentType.PROOF.value));
            logger.info("Comparing M2:\n{}\n{}", serverM2.toByteArray(), this.byteM2);
        } else {
            throw new UnexpectedXPCResponseException("Failed to request key proof!");
        }
    }

    private byte[] packDeviceInfo() throws IOException {
        byte[] altIRK = new byte[] {
                (byte) -31, (byte) 70, (byte) 97, (byte) 108, (byte) 116,
                (byte) 73, (byte) 82, (byte) 75, (byte) -128, (byte) -23,
                (byte) -24, (byte) 45, (byte) -64, (byte) 106, (byte) 73,
                (byte) 121, (byte) 107, (byte) 86, (byte) 111, (byte) 84,
                (byte) 0, (byte) 25, (byte) -79, (byte) -57, (byte) 123 };

        Map<String, Object> mapInfo = new HashMap<>();
        mapInfo.put("altIRK", altIRK);
        mapInfo.put("btAddr", "11:22:33:44:55:66");
        mapInfo.put("mac", new byte[] { (byte) 17, (byte) 34, (byte) 51, (byte) 68, (byte) 85, (byte) 102 });
        mapInfo.put("remotepairing_serial_number", "AAAAAAAAAAAA");
        mapInfo.put("accountID", this.identifier);
        mapInfo.put("model", "computer-model");
        mapInfo.put("name", PLATFORM_NODE);

        return OPack.encode(mapInfo);
    }

    private void savePairedRecordOnPeer() throws IOException, InterruptedException, XPCException {
        byte[] derivedKey = generateDerivedKeyViaHKDF("Pair-Setup-Encrypt-Salt", "Pair-Setup-Encrypt-Info");
        byte[] signBuf = generateDerivedKeyViaHKDF("Pair-Setup-Controller-Sign-Salt", "Pair-Setup-Controller-Sign-Info");

        this.ed25519PrivateKey = new Ed25519PrivateKeyParameters(new SecureRandom());
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byteArrayOutputStream.write(signBuf);
        byteArrayOutputStream.write(this.identifier.getBytes());
        byteArrayOutputStream.write(ed25519PrivateKey.generatePublicKey().getEncoded());

        Ed25519Signer ed25519Signer = new Ed25519Signer();
        ed25519Signer.init(true, this.ed25519PrivateKey);
        ed25519Signer.update(byteArrayOutputStream.toByteArray(), 0, byteArrayOutputStream.size());
        this.signature = ed25519Signer.generateSignature();

        List<Map<String, Object>> tlvList = new ArrayList<>();
        tlvList.add(Map.of("type", PairingDataComponentType.IDENTIFIER, "data", this.identifier.getBytes()));
        tlvList.add(Map.of("type", PairingDataComponentType.PUBLIC_KEY, "data", ed25519PrivateKey.generatePublicKey().getEncoded()));
        tlvList.add(Map.of("type", PairingDataComponentType.SIGNATURE, "data", this.signature));
        tlvList.add(Map.of("type", PairingDataComponentType.INFO, "data", packDeviceInfo()));
        byte[] tlv = PairingDataComponentTLVBuf.build(tlvList);

        ByteArrayOutputStream nonce = new ByteArrayOutputStream();
        nonce.write(new byte[]{ 0x00, 0x00, 0x00, 0x00 });
        nonce.write("PS-Msg05".getBytes());
        byte[] encryptedData = encryptBytesViaCipher(new ChaCha20Poly1305(), derivedKey, tlv, nonce.toByteArray(), "".getBytes());

        tlvList = new ArrayList<>();
        tlvList.add(Map.of("type", PairingDataComponentType.ENCRYPTED_DATA, "data", Arrays.copyOfRange(encryptedData, 0, 255)));
        tlvList.add(Map.of("type", PairingDataComponentType.ENCRYPTED_DATA, "data", Arrays.copyOfRange(encryptedData, 255, encryptedData.length)));
        tlvList.add(Map.of("type", PairingDataComponentType.STATE, "data", new byte[]{ 0x05 }));
        tlv = PairingDataComponentTLVBuf.build(tlvList);

        Map<String, Object> pairingData = Map.of(
                DATA, tlv,
                KIND, SETUP_MANUAL_PAIRING,
                SENDING_HOST, PLATFORM_NODE,
                START_NEW_SESSION, false
        );
        byte[] responseBytes = sendReceivePairingData(pairingData);
        Map<Object, byte[]> responseTLV = PairingDataComponentTLVBuf.parse(responseBytes);
        if (responseTLV.get(PairingDataComponentType.ENCRYPTED_DATA.value) != null) {
            encryptedData = responseTLV.get(PairingDataComponentType.ENCRYPTED_DATA.value);

            nonce = new ByteArrayOutputStream();
            nonce.write(new byte[]{ 0x00, 0x00, 0x00, 0x00 });
            nonce.write("PS-Msg06".getBytes());
            byte[] key = decryptBytesViaCipher(new ChaCha20Poly1305(), derivedKey, encryptedData, nonce.toByteArray(), "".getBytes());
            Map<Object, byte[]> tlvMapping = PairingDataComponentTLVBuf.parse(key);

            if (tlvMapping.containsKey(PairingDataComponentType.ERROR.value)) {
                logger.error("{} [iOS] Failed to save pair record on peer!", this.deviceUDID);
            }
        }
    }

    private void initClientServerMainEncryptionKeys() {
        this.clientDerivedKey = generateDerivedKeyViaHKDF("", "ClientEncrypt-main");
        this.serverDerivedKey = generateDerivedKeyViaHKDF("", "ServerEncrypt-main");
    }

    private void createRemoteUnlock() throws XPCException, InterruptedException {
        Map<String, Object> mapping = Map.of(
                REQUEST, Map.of(
                        "_0", Map.of(
                                "createRemoteUnlockKey", Map.of()
                        )
                )
        );
        Map<String, JsonElement> response = sendReceiveEncryptionRequest(mapping);
        if (response.containsKey("errorExtended")) {
            this.remoteUnlockHostKey = null;
        } else {
            this.remoteUnlockHostKey = response
                    .get("createRemoteUnlockKey").getAsJsonObject()
                    .get("hostKey").getAsString();
        }
    }

    private Map<String, JsonElement> sendReceiveHandshake(Map<String, ?> plain) throws InterruptedException, XPCException {
        Map<String, ?> requestMap = Map.of(
                REQUEST, Map.of(
                        "_0", Map.of(
                                "handshake", Map.of("_0", plain)
                        )
                )
        );
        Map<String, JsonElement> responseMap = sendReceivePlainRequest(requestMap);
        return responseMap.get("response").getAsJsonObject()
                .get("_1").getAsJsonObject()
                .get("handshake").getAsJsonObject()
                .get("_0").getAsJsonObject().asMap();
    }

    private byte[] sendReceivePairingData(Map<String, ?> pairingData) throws InterruptedException, XPCException {
        sendPairingData(pairingData);
        return receivePairingData();
    }

    private void sendPairingData(Map<String, ?> pairingData) throws XPCException {
        Map<String, Object> mapping = Map.of(
                EVENT, Map.of(
                        "_0", Map.of(
                                "pairingData", Map.of("_0", pairingData)
                        )
                )
        );
        sendPlainRequest(mapping, true);
    }

    private byte[] receivePairingData() throws InterruptedException {
        while (this.remoteXPCConnection.replyMapping.isEmpty()) {
            TimeUnit.MILLISECONDS.sleep(100);
        }
        Map<String, JsonElement> plain = getPlainFromReplyMapping(this.remoteXPCConnection.replyMapping);
        Map<String, JsonElement> event = plain.get(EVENT).getAsJsonObject()
                .get("_0").getAsJsonObject().asMap();
        if (event.containsKey("awaitingUserConsent")) {
            this.remoteXPCConnection.replyMapping.clear();
            return receivePairingData();
        }
        Gson gson = new Gson();
        JsonElement data = event.get("pairingData").getAsJsonObject()
                .get("_0").getAsJsonObject()
                .get("data");
        return gson.fromJson(data, byte[].class);
    }

    private Map<String, JsonElement> sendReceivePlainRequest(Map<String, ?> plain) throws InterruptedException, XPCException {
        sendPlainRequest(plain, true);
        while (this.remoteXPCConnection.replyMapping.isEmpty()) {
            TimeUnit.MILLISECONDS.sleep(100);
        }
        return getPlainFromReplyMapping(this.remoteXPCConnection.replyMapping);
    }

    private void sendPlainRequest(Map<String, ?> plain, boolean wantingReply) throws XPCException {
        Map<String, Object> requestMap = Map.of(
                "mangledTypeName", "RemotePairing.ControlChannelMessageEnvelope",
                VALUE, Map.of(
                        MESSAGE, Map.of("plain", Map.of("_0", plain)),
                        "originatedBy", "host",
                        "sequenceNumber", this.sequenceNumber
                )
        );
        this.remoteXPCConnection.sendRequest(requestMap, wantingReply);
        this.sequenceNumber ++;
    }

    private Map<String, JsonElement> getPlainFromReplyMapping(Map<String, Object> replyMapping) {
        Gson gson = new Gson();
        return gson.toJsonTree(replyMapping).getAsJsonObject()
                .get(VALUE).getAsJsonObject()
                .get(MESSAGE).getAsJsonObject()
                .get("plain").getAsJsonObject()
                .get("_0").getAsJsonObject().asMap();
    }

    private Map<String, JsonElement> sendReceiveEncryptionRequest(Map<String, Object> request) throws XPCException, InterruptedException {
        ByteBuffer buffer = ByteBuffer.allocate(12);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.putLong(encryptedSequenceNumber);
        byte[] nonce = buffer.array();

        Gson gson = new Gson();
        String jsonString = gson.toJson(request);

        byte[] encryptionData = encryptBytesViaCipher(this.clientCipher, this.clientDerivedKey, jsonString.getBytes(), nonce, "".getBytes());
        sendEncryptionRequest(encryptionData);

        while (this.remoteXPCConnection.replyMapping.isEmpty()) {
            TimeUnit.MILLISECONDS.sleep(100);
        }
        encryptionData = getEncryptionFromReplyMapping(this.remoteXPCConnection.replyMapping);
        byte[] jsonBytes = decryptBytesViaCipher(this.serverCipher, this.serverDerivedKey, encryptionData, nonce, "".getBytes());

        String responseJsonString = new String(jsonBytes, StandardCharsets.UTF_8);
        return gson.fromJson(responseJsonString, JsonElement.class).getAsJsonObject()
                .get("response").getAsJsonObject()
                .get("_1").getAsJsonObject().asMap();
    }

    private void sendEncryptionRequest(byte[] encryptionData) throws XPCException {
        Map<String, Object> mapping = Map.of(
                "mangledTypeName", "RemotePairing.ControlChannelMessageEnvelope",
                VALUE, Map.of(
                        MESSAGE, Map.of(
                                "streamEncrypted", Map.of("_0", encryptionData)
                        ),
                        "originatedBy", "host",
                        "sequenceNumber", this.sequenceNumber
                )
        );
        remoteXPCConnection.sendRequest(mapping, true);
        this.encryptedSequenceNumber ++;
    }

    private byte[] getEncryptionFromReplyMapping(Map<String, Object> replyMapping) {
        Gson gson = new Gson();
        JsonElement encryptionData = gson.toJsonTree(replyMapping).getAsJsonObject()
                .get(VALUE).getAsJsonObject()
                .get(MESSAGE).getAsJsonObject()
                .get("streamEncrypted").getAsJsonObject()
                .get("_0");
        return gson.fromJson(encryptionData, byte[].class);
    }

    private byte[] generateDerivedKeyViaHKDF(String salt, String info) {
        byte[] derivedKey = new byte[32];
        byte[] saltBytes = salt.getBytes();
        if (salt.isEmpty()) {
            saltBytes = new byte[64];
        }
        HKDFParameters hkdfParameters = new HKDFParameters(this.encryptionKey, saltBytes, info.getBytes());
        HKDFBytesGenerator hkdfBytesGenerator = new HKDFBytesGenerator(new SHA512Digest());
        hkdfBytesGenerator.init(hkdfParameters);
        hkdfBytesGenerator.generateBytes(derivedKey, 0, 32);
        return derivedKey;
    }

    private byte[] encryptBytesViaCipher(ChaCha20Poly1305 cipher, byte[] derivedKey, byte[] data, byte[] nonce, byte[] extraBytes) {
        KeyParameter keyParameter = new KeyParameter(derivedKey);
        CipherParameters cipherParameters = new AEADParameters(keyParameter, 128, nonce, extraBytes);
        cipher.init(true, cipherParameters);
        byte[] encryptedData = new byte[cipher.getOutputSize(data.length)];
        int length = cipher.processBytes(data, 0, data.length, encryptedData, 0);
        try {
            cipher.doFinal(encryptedData, length);
        } catch (InvalidCipherTextException e) {
            logger.error(e.getMessage(), e);
        }
        return encryptedData;
    }

    private byte[] decryptBytesViaCipher(ChaCha20Poly1305 cipher, byte[] derivedKey, byte[] data, byte[] nonce, byte[] extraBytes) {
        KeyParameter keyParameter = new KeyParameter(derivedKey);
        CipherParameters cipherParameters = new AEADParameters(keyParameter, 128, nonce, extraBytes);
        cipher.init(false, cipherParameters);
        byte[] decryptedData = new byte[cipher.getOutputSize(data.length)];
        int length = cipher.processBytes(data, 0, data.length, decryptedData, 0);
        try {
            cipher.doFinal(decryptedData, length);
        } catch (InvalidCipherTextException e) {
            logger.error(e.getMessage(), e);
        }
        return decryptedData;
    }

    @Override
    public void close() {
        if (this.remoteXPCConnection != null) {
            this.remoteXPCConnection.close();
        }
        if (this.remoteTCPConnection != null) {
            this.remoteTCPConnection.stopTunnel();
        }

        if (this.lockdownTunnel != null) {
            this.lockdownTunnel.stopTunnel();
        }
    }

    public UserspaceTunnel getUserspaceTunnel() {
        if (lockdownTunnel != null) {
            return lockdownTunnel.getUserspaceTunnel();
        }
        return remoteTCPConnection == null ? null : remoteTCPConnection.getUserspaceTunnel();
    }
}