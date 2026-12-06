package com.xiao.ios.lockdown;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.message.*;

import com.xiao.ios.usbmuxd.*;
import com.xiao.ios.usbmuxd.muxdMessage.PairRecord;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.osgi.framework.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class LockdownClient implements Closeable {

    private static final Logger logger = LoggerFactory.getLogger(LockdownClient.class);

    public static final String ACCESSIBILITY_DOMAIN = "com.apple.Accessibility";
    public static final String WIFI_DOMAIN = "com.apple.mobile.wireless_lockdown";
    public static final String ASSISTIVE_TOUCH_KEY = "AssistiveTouchEnabledByiTunes";
    public static final String MONO_AUDIO_KEY = "MonoAudioEnabledByiTunes";
    public static final String CLOSE_CAPTIONING_KEY = "ClosedCaptioningEnabledByiTunes";
    public static final String INVERT_DISPLAY_KEY = "InvertDisplayEnabledByiTunes";
    public static final String ZOOM_TOUCH_KEY = "ZoomTouchEnabledByiTunes";
    public static final String SPEAK_AUTO_KEY = "SpeakAutoCorrectionsEnabledByiTunes";
    public static final String INTERNATIONAL_KEY = "com.apple.international";
    public static final String LOCKDOWN_LABEL = "xcodebuild";

    public static final String SERVICE_NAME = "com.apple.instruments.remoteserver";
    public static final String SERVICE_NAME_IOS_14 = SERVICE_NAME + ".DVTSecureSocketProxy";

    protected static final String[] DOMAINS = {
            "com.apple.disk_usage",
            "com.apple.disk_usage.factory",
            "com.apple.mobile.battery",
            // "com.apple.mobile.debug",
            "com.apple.iqagent",
            "com.apple.purplebuddy",
            "com.apple.PurpleBuddy",
            "com.apple.mobile.chaperone",
            "com.apple.mobile.third_party_termination",
            "com.apple.mobile.lockdownd",
            "com.apple.mobile.lockdown_cache",
            "com.apple.xcode.developerdomain",
            INTERNATIONAL_KEY,
            "com.apple.mobile.data_sync",
            "com.apple.mobile.tethered_sync",
            "com.apple.mobile.mobile_application_usage",
            "com.apple.mobile.backup",
            "com.apple.mobile.nikita",
            "com.apple.mobile.restriction",
            "com.apple.mobile.user_preferences",
            "com.apple.mobile.sync_data_class",
            "com.apple.mobile.software_behavior",
            "com.apple.mobile.iTunes.SQLMusicLibraryPostProcessCommands",
            "com.apple.mobile.iTunes.accessories",
            "com.apple.mobile.internal",    // < iOS 4.0+
            WIFI_DOMAIN,  // < iOS 4.0+
            "com.apple.fairplay",
            "com.apple.iTunes",
            "com.apple.mobile.iTunes.store",
            "com.apple.mobile.iTunes",
            "com.apple.fmip",
            ACCESSIBILITY_DOMAIN
    };

    private LockdownStream lockdownStream;
    private LockdownServiceEntryStream lockdownServiceEntryStream;
    private PairRecord pairRecord;
    private MuxdClient muxdClient;
    private String productVersion = null;

    private MuxdDeviceInfos device;
    private DeviceSSLSocketFactory sslSocketFactory;


    public LockdownClient(LockdownStream lockdownStream) {
        this.lockdownStream = lockdownStream;
    }

    private LockdownClient(MuxdDeviceInfos device, MuxdClient muxdClient) {
        this.device = device;
        this.muxdClient = muxdClient;
    }

    public static LockdownClient connect(MuxdDeviceInfos device) {
        return connect(MuxdDeviceClientFactory.create(device.getUDID(), "LockdownClient"), device);
    }

    public static LockdownClient connect(MuxdClient muxdClient, MuxdDeviceInfos device) {
        LockdownClient client = new LockdownClient(device, muxdClient);
        client.lockdownStream = connectLockdown(device,muxdClient);
        client.pairRecord = muxdClient.getPairRecord();
        client.lockdownServiceEntryStream = new LockdownServiceEntryStream(client.lockdownStream.getRawStream());

        return client;
    }

    public String productVersion() throws LockdownException {
        if (productVersion == null) {
            GetValueRequest getValueRequest = new GetValueRequest();
            getValueRequest.setKey("ProductVersion");
            try {
                lockdownStream.writeLockdownMessage(getValueRequest);
            } catch (IOException e) {
                throw new LockdownException("ProductVersion lockdown response error", e);
            }

            LockdownResponse<NSDictionary> versionResponse = null;
            try {
                versionResponse = lockdownStream.readLockdownResponse(LockdownResponse.class);
            } catch (Exception e) {
                throw new LockdownException("ProductVersion version response error", e);
            }
            productVersion = ((NSString) versionResponse.Value).getContent();
        }
        return productVersion;
    }

    public Version getProductVersion() throws LockdownException {
        return new Version(productVersion());
    }

    public String startSession() throws IOException, LockdownException {
        StartSessionResponse startSessionResponse = null;
        try {
            startSessionResponse = lockdownServiceEntryStream.startSession(pairRecord);
        } catch (Exception e) {
            throw new LockdownException("start session exception", e);
        }

        String sessionID = startSessionResponse.getSessionID();
        if (sessionID == null) {
            throw new LockdownException("start session Failed");
        }

        // Enable SSL if needed
        sslSocketFactory = new DeviceSSLSocketFactory(pairRecord.HostCertificate, pairRecord.HostPrivateKey);
        if (startSessionResponse.isEnableSessionSSL()) {
            enableServiceSSL();
        }

        return sessionID;
    }

    public void startService(String serviceName, String deviceId) throws LockdownException, IOException, DeviceScreenLockException {
        startService(serviceName, deviceId, 0);
    }

    public void startService(String serviceName, String deviceId, int readTimeoutMillis) throws LockdownException, IOException, DeviceScreenLockException {
        if (readTimeoutMillis < 0) throw new IllegalArgumentException("Negative service read timeout");
        if (readTimeoutMillis > 0) lockdownStream.getRawStream().getSocket().setSoTimeout(readTimeoutMillis);
        logger.info("Starting service {} on {}", serviceName, deviceId);
        // Start Service
        startHandshake();

        productVersion = productVersion();
        if (serviceName.equals(SERVICE_NAME_IOS_14) || serviceName.equals(SERVICE_NAME)) {
            if (productVersion.compareTo("14.0") >= 0) {
                serviceName = SERVICE_NAME_IOS_14;
            }
            serviceName = SERVICE_NAME;
        }

        String sessionID = startSession();

        StartServiceResponse startServiceResponse;

        startServiceResponse = lockdownServiceEntryStream.startService(serviceName, null);

        if (startServiceResponse.getPort() == 0) {
            logger.error("startService {} Failed!! port = 0!", serviceName);
            throw new LockdownException("startService " + serviceName + " Failed!! port = 0!");
        }

        // We can close the current stream
        stopLockdownService(sessionID);

        // We create the new one with the right port
        LockdownServiceDescriptor descriptor = new LockdownServiceDescriptor(
                startServiceResponse.getPort(),
                startServiceResponse.getService(),
                startServiceResponse.isEnableServiceSSL());
        switchToService(descriptor, readTimeoutMillis);
    }

    public void startService2(String serviceName, String deviceId) throws LockdownException, IOException, DeviceScreenLockException {
        logger.info("Starting service2 {} on {}", serviceName, deviceId);

//        String sessionID = startSession();

        StartServiceResponse startServiceResponse;

        startServiceResponse = lockdownServiceEntryStream.startService(serviceName, null);

        if (startServiceResponse.getPort() == 0) {
            logger.error("startService {} Failed!! port = 0!", serviceName);
            throw new LockdownException("startService " + serviceName + " Failed!! port = 0!");
        }

        // We can close the current stream
//        stopLockdownService(sessionID);

        // We create the new one with the right port
        LockdownServiceDescriptor descriptor = new LockdownServiceDescriptor(
                startServiceResponse.getPort(),
                startServiceResponse.getService(),
                startServiceResponse.isEnableServiceSSL());
        switchToService(descriptor);
    }

    private void switchToService(LockdownServiceDescriptor descriptor) throws LockdownException, IOException {
        switchToService(descriptor, 0);
    }

    private void switchToService(LockdownServiceDescriptor descriptor, int readTimeoutMillis) throws LockdownException, IOException {
        muxdClient = MuxdDeviceClientFactory.create(device.getUDID(), "LockdownClient-Service-" + descriptor.serviceName);
        if (readTimeoutMillis > 0) muxdClient.getUsbmuxdStream().getSocket().setSoTimeout(readTimeoutMillis);

        boolean lockdownOpened = muxdClient.connect(device.getDeviceID(), descriptor.port);
        if (!lockdownOpened) {
            logger.error("send lockdown CONNECT Failed");
            throw new LockdownException("Can't Connect to port" + descriptor.port);
        }

        this.lockdownStream = new LockdownStream(muxdClient.getUsbmuxdStream());

        sslSocketFactory = new DeviceSSLSocketFactory(pairRecord.HostCertificate, pairRecord.HostPrivateKey);
        if (descriptor.enableServiceSSL) {
            enableServiceSSL();
        }
    }

    private void stopLockdownService(String sessionID) throws LockdownException {
        try {
            LockdownResponse<NSDictionary> stopSessionResponse = null;
            try {
                stopSessionResponse = lockdownServiceEntryStream.stopSession(sessionID);
            } catch (Exception e) {
                throw new LockdownException("stop session " + " Failed!!", e);
            }

            if (stopSessionResponse.getRequest() == null || !stopSessionResponse.getRequest().equals("StopSession")) {
                logger.error("stop session failed");
                throw new LockdownException("stop session failed");
            }
        }
        finally {
            try {
                // We don't need anymore
                lockdownServiceEntryStream.close();
            }
            catch (Exception e)
            {
                // Nothing
            }
            lockdownServiceEntryStream = null;
        }
    }

    public LockdownStream getLockdownStream() {
        return this.lockdownStream;
    }

    public boolean startHandshake() throws LockdownException {
        LockdownMessage queryTypeMessage = new QueryTypeMessage();
        queryTypeMessage.setLabel(MuxdInfo.LockdownMessage.LABEL);
        try {
            lockdownStream.writeLockdownMessage(queryTypeMessage);
        } catch (IOException e) {
            throw new LockdownException("start lockdown service, writeLockdownMessage failed");
        }

        LockdownResponse<NSDictionary> response = null;
        try {
            response = lockdownStream.readLockdownResponse(LockdownResponse.class);
        } catch (Exception e) {
            throw new LockdownException("start lockdown service, readLockdownResponse failed", e);
        }

        if (response != null && response.Type.equals(MuxdInfo.LOCKDOWN_SERVICE_NAME)) {
            // None
        } else {
            logger.error("Sending queryType response error message");
            throw new LockdownException("Sending queryType response error message");
        }
        return true;
    }

    private void enableServiceSSL() throws IOException, LockdownException {
        lockdownStream.getRawStream().enableSSL(sslSocketFactory);
    }

    public void bypassSSL(boolean disable) {
        lockdownStream.getRawStream().bypassSSL(disable);
    }

    public <T> T getValue(String key) throws LockdownException {
        return getValue(key, null);
    }

    public <T> T getValue(String key, String domain) throws LockdownException {
        logger.info("Getting {} form domain {}", key, domain);
        GetValueRequest request = new GetValueRequest();
        if (key != null) {
            request.setKey(key);
        }
        if (domain != null) {
            request.setDomain(domain);
        }

        request.setLabel(LOCKDOWN_LABEL);

        try {
            lockdownStream.writeLockdownMessage(request);
        } catch (IOException e) {
            throw new LockdownException("ProductVersion response error", e);
        }

        LockdownResponse<NSDictionary> response = null;
        try {
            response = lockdownStream.readLockdownResponse(LockdownResponse.class);
        } catch (Exception e) {
            throw new LockdownException("getValue response error for", e);
        }
        return (T) response.Value;
    }

    public <T> void setValue(String domain, String key, T value) throws LockdownException {
        SetValueRequest<T> request = new SetValueRequest<>();
        request.setKey(key);
        request.setLabel(LOCKDOWN_LABEL);
        request.setDomain(domain);
        request.setValue(value);
        try {
            lockdownStream.writeLockdownMessage(request);
        } catch (IOException e) {
            throw new LockdownException("SetValue write error", e);
        }
        try {
            lockdownStream.readLockdownResponse(LockdownResponse.class);
        } catch (Exception e) {
            throw new LockdownException("SetValue read error", e);
        }
    }

    public String getCPUArchitecture() throws LockdownException {
        return getValue("CPUArchitecture");
    }

    public String getBuildVersion() throws LockdownException {
        return getValue("BuildVersion");
    }

    public String getProductName() throws LockdownException {
        return getValue("ProductName");
    }

    public String getProductType() throws LockdownException {
        return getValue("ProductType");
    }

    public String getDeviceName() throws LockdownException {
        return getValue("DeviceName");
    }

    public String getDeviceClass() throws LockdownException {
        return getValue("DeviceClass");
    }

    public String getFirmwarePreflightInfo() throws LockdownException {
        return getValue("FirmwarePreflightInfo");
    }

    public String getEcid() throws LockdownException {
        return getValue("UniqueChipID");
    }

    public String getDate() throws LockdownException {
        return getValue("TimeIntervalSince1970");
    }

    public String getLanguage() throws LockdownException {
        return getValue("language", INTERNATIONAL_KEY);
    }

    public void setLanguage(String language) throws LockdownException {
        setValue(INTERNATIONAL_KEY, "Language", language);
    }

    public String getLocale() throws LockdownException {
        return getValue("Locale", INTERNATIONAL_KEY);
    }

    public void setLocale(String locale) throws LockdownException {
        setValue(INTERNATIONAL_KEY, "Locale", locale);
    }

    public void enterRecovery() throws IOException, LockdownException {
        // send request EnterRecovery
        NSDictionary request = new NSDictionary();
        request.put("Label", "UFTMLabel");
        request.put("Request", "EnterRecovery");

        lockdownStream.writePlist(request, true);
        lockdownStream.readLockdownResponse();
    }

    public boolean isAssistiveTouchOpen() {
        boolean open = false;
        try {
            NSNumber value1 = getValue(ASSISTIVE_TOUCH_KEY, ACCESSIBILITY_DOMAIN);
            open = value1.boolValue();
        } catch (Exception e) {
            logger.error("Could not read Key: AssistiveTouchEnabledByiTunes", e);
        }
        return open;
    }

    public void openAssistiveTouch(boolean value) {
        try {
            setValue(ACCESSIBILITY_DOMAIN, ASSISTIVE_TOUCH_KEY, new NSNumber(value));
        } catch (Exception e) {
            logger.error("Could not open/close assistive touch", e);
        }
    }

    public boolean isVoiceOverOpen() {
        boolean open = false;
        try {
            NSNumber value1 = getValue("VoiceOverTouchEnabledByiTunes", ACCESSIBILITY_DOMAIN);
            open = value1.boolValue();
        } catch (Exception e) {
            logger.error("Could not read Key: VoiceOverTouchEnabledByiTunes", e);
        }
        return open;
    }

    public void openVoiceOver(boolean value) {
        try {
            setValue(ACCESSIBILITY_DOMAIN, "VoiceOverTouchEnabledByiTunes", new NSNumber(value));
        } catch (Exception e) {
            logger.error("failed to open/close VoiceOver", e);
        }
    }

    // wifi connection the iturs
    public boolean isWifiConnectionEnabler() {
        boolean open = false;
        try {
            NSNumber value1 = getValue("EnableWifiConnections", WIFI_DOMAIN);
            open = value1.boolValue();
        } catch (Exception e) {
            logger.error("Could not read Key: EnableWifiConnections", e);
        }
        return open;
    }

    public void openWifiConnection(boolean value) {
        try {
            setValue(WIFI_DOMAIN, "EnableWifiConnections", new NSNumber(value));
        } catch (Exception e) {
            logger.error("failed to open/close WifiConnection", e);
        }
    }

    public boolean isEnableWifiPairing() {
        boolean res = false;
        try {
            getValue(WIFI_DOMAIN, "EnableWifiPairing");
        } catch (Exception e) {
            logger.error("Could not read value from 'com.apple.mobile.wireless_lockdown'", e);
        }
        return res;
    }

    public void getIconState() throws IOException, LockdownException {
        NSDictionary command = new NSDictionary();
        command.put("command", "getIconState");
        command.put("formatVersion", new NSNumber(2));
        lockdownStream.writeLockdownMessage(command);
        lockdownStream.readLockdownResponse();
    }

    // Not work
    public boolean isMonoAudioKeyOpen() {
        boolean open = false;
        try {
            NSNumber value = getValue(MONO_AUDIO_KEY, ACCESSIBILITY_DOMAIN);
            open = value.boolValue();
        } catch (Exception e) {
            logger.error("Could not read monoAudioKey", e);
        }
        return open;
    }

    public void openMonoAudio(boolean value) {
        try {
            setValue(ACCESSIBILITY_DOMAIN, MONO_AUDIO_KEY, new NSNumber(value));
        } catch (Exception e) {
            logger.error("failed to open/close monoAudio", e);
        }
    }

    public boolean isZoomTouchOpen() {
        boolean open = false;
        try {
            NSNumber value1 = getValue(ZOOM_TOUCH_KEY, ACCESSIBILITY_DOMAIN);
            open = value1.boolValue();
        } catch (Exception e) {
            logger.error("Could not read zoomTouchKey", e);
        }
        return open;
    }

    public void openZoomTouch(boolean value) {
        try {
            setValue(ACCESSIBILITY_DOMAIN, ZOOM_TOUCH_KEY, new NSNumber(value));
        } catch (Exception e) {
            logger.error("failed to open/close zoomTouchKey", e);
        }
    }

    public boolean isSpeakAutoOpen() {
        boolean open = false;
        try {
            NSNumber value1 = getValue(SPEAK_AUTO_KEY, ACCESSIBILITY_DOMAIN);
            open = value1.boolValue();
        } catch (Exception e) {
            logger.error("Could not read Key: speakAutoKey", e);
        }
        return open;
    }

    public void openSpeakAuto(boolean value) {

        try {
            setValue(ACCESSIBILITY_DOMAIN, SPEAK_AUTO_KEY, new NSNumber(value));
        } catch (Exception e) {
            logger.error("failed to open/close speakAutoKey ", e);
        }
    }

    public boolean isDarkModel() {
        boolean isDark = false;
        try {
            NSNumber value1 = getValue(INVERT_DISPLAY_KEY, ACCESSIBILITY_DOMAIN);
            isDark = value1.boolValue();
        } catch (Exception e) {
            logger.error("Could not read invertDisplayKey", e);
        }
        return !isDark;
    }

    public void invertDisplayModule(boolean value) {
        try {
            setValue(ACCESSIBILITY_DOMAIN, INVERT_DISPLAY_KEY, new NSNumber(value));
        } catch (Exception e) {
            logger.error("failed to open/close invertDisplayKey", e);
        }
    }

    public boolean isShareiPhoneAnalyticsEnabled() {
        boolean res = false;
        try {
            getValue("com.apple.MobileDeviceCrashCopy", "ShouldSubmit");
        } catch (Exception e) {
            logger.error("Could not read value from 'com.apple.MobileDeviceCrashCopy' Exception:", e);
        }
        return res;
    }

    public Map<String, String> getAllDomains() throws LockdownException {
        Map<String, String> res = new HashMap<>();
        for (String d : DOMAINS) {
            String result = getValue(null, d);
            res.put(d, result);
        }
        return res;
    }

    @Override
    public void close() throws IOException {
        if (null != lockdownServiceEntryStream) {
            lockdownServiceEntryStream.close();
            lockdownServiceEntryStream = null;
            lockdownStream=null;
            muxdClient=null;
        }
        if (null != lockdownStream) {
            lockdownStream.close();
            lockdownStream=null;
            muxdClient=null;
        }
        if (null != muxdClient) {
            muxdClient.close();
            muxdClient=null;
        }
    }


    public static LockdownClient connectService(MuxdDeviceInfos device, String serviceName, MuxdClient muxdclient) throws DeviceScreenLockException {
        LockdownClient lockdownClient = null;
        try {
            lockdownClient = LockdownClient.connect(muxdclient, device);
            lockdownClient.startService(serviceName, device.getUDID());
            return lockdownClient;
        } catch (IOException | LockdownException e) {
            logger.error("Error for connect service " + serviceName, e);
            try {
                lockdownClient.close();
            } catch (IOException ex) {
                // none
            }
            return null;
        }
    }

    // from MuxdClient
    public static LockdownStream connect(MuxdDeviceInfos device,MuxdClient muxdclient) {
        try {
            return connect(device, LockdownServiceDescriptor.defaultServerDescriptor,muxdclient);
        } catch (Exception e) {
            logger.error("failed to connect device " + device.getUDID(), e);
            return null;
        }
    }

    // this is for connect lockdown server
    public static LockdownStream connect(MuxdDeviceInfos device, String serviceName, MuxdClient muxdclient) {
        try {
            LockdownClient lockdownClient = LockdownClient.connect(muxdclient, device);
            lockdownClient.startService(serviceName, device.getUDID());
            return lockdownClient.getLockdownStream();
        } catch (Exception e) {
            logger.error("Error for connect Server " + serviceName, e);
            return null;
        }
    }

    public static LockdownStream connect(MuxdDeviceInfos device, LockdownServiceDescriptor descriptor,MuxdClient muxdclient) throws IOException {
        try {
            PairRecord pairRecord = muxdclient.readPairRecordData(device);
            muxdclient.setPairRecord(pairRecord);
        } catch (Exception e) {
            throw new IOException("could not read the pair", e);
        }

        LockdownStream lockdownStream = new LockdownStream(muxdclient.getUsbmuxdStream());
        boolean lockdownOpened = muxdclient.connect(device.getDeviceID(), descriptor.port);
        if (!lockdownOpened) {
            logger.error("send lockdown CONNECT Failed");
            throw new IOException("Can't Connect to port" + descriptor.port);
        }
        return lockdownStream;
    }

    public static LockdownStream connectLockdown(MuxdDeviceInfos device,MuxdClient muxdclient) {
        return connect(device,muxdclient);
    }


    public  boolean isIosBiggerThan14() {

        try (LockdownClient lockdownClient = LockdownClient.connect(MuxdDeviceClientFactory.create(device.getUDID(), "MuxdDeviceInfos"), device)) {
            Version iOSVersion = lockdownClient.getProductVersion();
            if (iOSVersion.getMajor() >= 14) {
                return true;
            }
        } catch (LockdownException | IOException e) {
            logger.debug("isIosBiggerThan14", e);
        }
        return false;
    }

}
