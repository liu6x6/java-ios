package com.xiao.ios.lockdown.lockdownService.mobileActivation;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public class MobileActivationLockdownClient extends BaseLockdownClient {

    private static final Logger logger = LoggerFactory.getLogger("MobileActivationLockdownClient");
    private static final String SERVICE_NAME = "com.apple.mobileactivationd";

    private static final String ACTIVATION_USER_AGENT_IOS = "iOS Device Activator (MobileActivation-20 built on Jan 15 2012 at 19:07:28)";
    private static final String ACTIVATION_DEFAULT_URL = "https://albert.apple.com/deviceservices/deviceActivation";
    private static final String ACTIVATION_DRM_HANDSHAKE_DEFAULT_URL = "https://albert.apple.com/deviceservices/drmHandshake";
    private static final String VALUE = "value";
    private static final String COMMAND = "Command";
    private static final HashMap<String, String> DEFAULT_HEADERS = new HashMap<>();

    private final MuxdDeviceInfos device;

    static {
        DEFAULT_HEADERS.put("'Accept'", "application/xml");
        DEFAULT_HEADERS.put("User-Agent", ACTIVATION_USER_AGENT_IOS);
        DEFAULT_HEADERS.put("Expect", "100-continue");
    }

    public MobileActivationLockdownClient(MuxdDeviceInfos device, LockdownClient lockdownClient) {
        super(lockdownClient);
        this.device = device;
    }

    public String getState() throws IOException, LockdownException, DeviceScreenLockException {
        NSDictionary resp = sendCommand("GetActivationStateRequest");
        return resp.get(VALUE).toString();
    }

    private NSDictionary sendCommand(String command) throws IOException, LockdownException, DeviceScreenLockException {
        restartLockdown(device, SERVICE_NAME);
        NSDictionary cmd = new NSDictionary();
        cmd.put(COMMAND, command);
        getLockdownStream().writeLockdownMessage(cmd);
        return getLockdownStream().readLockdownResponse();
    }

    private NSDictionary sendCommand(String command, NSDictionary value) throws IOException, LockdownException {
        NSDictionary cmd = new NSDictionary();
        cmd.put(COMMAND, command);
        cmd.put(VALUE, value);

        getLockdownStream().writeLockdownMessage(cmd);
        NSDictionary resp = getLockdownStream().readLockdownResponse();
        logger.info("resp = {}", resp);
        return resp;
    }

    public void waitForActivationSession() throws IOException, LockdownException, DeviceScreenLockException {
        NSDictionary dictionary = (NSDictionary) createActivationSessionInfo();
        NSObject handshakeRequestMessage = dictionary.get("HandshakeRequestMessage");
        if (handshakeRequestMessage.equals(dictionary.get("HandshakeRequestMessage"))) {
            dictionary = (NSDictionary) createActivationSessionInfo();
            logger.info("ActivationSessionInfo: {}", dictionary);
        }
    }

    public void activate() throws IOException, LockdownException, InterruptedException, DeviceScreenLockException {
        NSDictionary blob = (NSDictionary) createActivationSessionInfo();
        HashMap<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/x-apple-plist");
        headers.put("'Accept'", "application/xml");
        headers.put("User-Agent", ACTIVATION_USER_AGENT_IOS);
        headers.put("Expect", "100-continue");
        NSDictionary content = post(ACTIVATION_DEFAULT_URL, (Map<String, String>) blob.toJavaObject(), headers);
        NSDictionary activationInfo = createActivationInfoWithSession(content);

        HashMap<String, String> data = new HashMap<>();
        data.put("activation-info", activationInfo.toASCIIPropertyList());
        NSDictionary response = post(ACTIVATION_DRM_HANDSHAKE_DEFAULT_URL, data, null);
        activateWithSession(response, null);
    }

    public void deactivate() throws IOException, LockdownException, DeviceScreenLockException {
        sendCommand("DeactivateRequest");
    }

    public NSObject createActivationSessionInfo() throws IOException, LockdownException, DeviceScreenLockException {
        NSDictionary resp = sendCommand("CreateTunnel1SessionInfoRequest");
        return resp.objectForKey(VALUE);
    }

    public NSDictionary createActivationInfoWithSession(NSDictionary handshakeResponse) throws IOException, LockdownException {
        return sendCommand("CreateTunnel1ActivationInfoRequest", handshakeResponse);
    }

    public void activateWithSession(NSDictionary activationRecord, NSDictionary headers) throws IOException, LockdownException, DeviceScreenLockException {
        NSDictionary data = new NSDictionary();
        data.put(COMMAND, "HandleActivationInfoWithSessionRequest");
        data.put(VALUE, activationRecord);
        if (null != headers) {
            data.put("ActivationResponseHeaders", headers);
        }
        restartLockdown(device, SERVICE_NAME);
        getLockdownStream().writeLockdownMessage(data);
    }

    // send post http
    private NSDictionary post(String url, Map<String, String> data, Map<String, String> headers) throws IOException, InterruptedException {
        if (null == headers) {
            headers = DEFAULT_HEADERS;
        }
        logger.info("Need to add default headers: {}", headers);
        // send post
        Gson gson = new Gson();
        JsonObject json = gson.toJsonTree(data).getAsJsonObject();

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(5000))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .method("POST", HttpRequest.BodyPublishers.ofString(json.toString()))
                .header("Cookie", "JSESSIONID=4f994730-32d7-4e22-a18b-25667ddeb636; userId=java11")
                .timeout(Duration.ofMillis(5009))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        logger.info("Post response = {}", response);
        return new NSDictionary();
    }
}
