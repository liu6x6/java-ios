package com.xiao.ios.lockdown.lockdownService.webinspector;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.lockdown.lockdownService.webinspector.utils.AutomationAvailability;
import com.xiao.ios.lockdown.lockdownService.webinspector.utils.WirTypes;
import com.xiao.ios.lockdown.lockdownService.webinspector.webprotocol.InspectorSession;
import com.xiao.ios.lockdown.lockdownService.webinspector.webprotocol.SessionProtocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;

/**
 * Legacy incomplete API. New callers should use com.xiao.ios.webinspector.WebInspector in the ios module.
 */
@Deprecated
public class WebinspectorService {
    static Logger logger = LoggerFactory.getLogger("WebinspectorService");
    public static final String APPLICATION_IDENTIFIER_KEY = "WIRApplicationIdentifierKey";
    public static final String PAGE_IDENTIFIER_KEY = "WIRPageIdentifierKey";
    public static final String SERVICE_NAME = "com.apple.webinspector";
    public static final String SAFARI = "com.apple.mobilesafari";

    private String connectionId;
    private AutomationAvailability state;
    private Map<String, Application> connectedApplication;
    private HashMap<String, HashMap<String, Page>> applicationPages = new HashMap<>();

    public final List<NSDictionary> wirEvents = new ArrayList<>();
    public final Map<String, NSDictionary> wirMessageResults = new HashMap<>();

    private LockdownClient lockdownClient;
    private LockdownStream lockdownStream;
    private String deviceUDID;
    private MuxdDeviceInfos device;


    public WebinspectorService(LockdownClient lockdownClient) {
        this.lockdownClient = lockdownClient;
    }

    public WebinspectorService(MuxdDeviceInfos device) throws IOException {
        connectionId = UUID.randomUUID().toString().toUpperCase();
        state = null;

        this.device = device;
        logger.info("Created web inspector service with {}", this.device);
        this.deviceUDID = device.getUDID();

        try (MuxdClient muxdClient = MuxdDeviceClientFactory.create(device.getUDID(), "WebinspectorService")) {
            this.lockdownStream = LockdownClient.connect(device, SERVICE_NAME,muxdClient);
        }
    }

    public void connect() {
        logger.info("Connecting {} to {} with {}", this.lockdownClient, this.deviceUDID, this.device);
        reportIdentifier();
        handleReceive(receiveMessage());
    }

    public void close() { // close
    }

    public InspectorSession automationSession(Application app) throws WebInspectorNotEnabledException {
        if (AutomationAvailability.NOT_AVAILABLE == state) {
            throw new WebInspectorNotEnabledException("Open a specific URL in Safari.");
        }
        String sessionId = UUID.randomUUID().toString().toUpperCase();
        forwardAutomationSessionRequest(sessionId, app.id);
        forwardGetListing(app.id);
        Page page = waitForPage(sessionId);
        forwardSocketSetup(sessionId, app.id, page.getId(), true);
        forwardGetListing(app.id);

        while (page.getAutomationSessionId() == null) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        SessionProtocol protocol = new SessionProtocol(this,sessionId,app,page);
        return new InspectorSession(protocol);
    }

    public Map<String, Collection<Page>> getOpenPages() {
        HashMap<String, Collection<Page>> apps = new HashMap<>();
        for (String appId : connectedApplication.keySet()) {
            forwardGetListing(appId);
        }

        for (Map.Entry<String, Application> entry : connectedApplication.entrySet()) {
            if (!applicationPages.containsKey(entry.getKey())) {
                String key = entry.getValue().name;
                apps.put(key, applicationPages.get(entry.getKey()).values());
            }
        }
        return apps;
    }

    public void openApp(String bundleId) {
        requestApplicationLaunch(bundleId);
        var pages = getOpenPages();
        Application application = waitForApplication(bundleId, bundleId);
        logger.info("Application {} is opened with pages {}", application, pages);
    }

    public void sendSocketData(String sessionId, String appId, int pageId, NSDictionary data) {
        forwardSocketData(sessionId, appId, pageId, data);
    }

    public void startCdp(String sessionId, String appId, int pageId) {
        forwardSocketSetup(sessionId, appId, pageId, false);
    }

    public void flushInput(int duration) {
        try {
            Thread.sleep(duration * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void reportIdentifier() {
        sendMessage("_rpc_reportIdentifier:", null);
    }

    private void sendMessage(String selector, NSDictionary arg) {
        if (arg == null) {
            arg = new NSDictionary();
        }
        arg.put("WIRConnectionIdentifierKey", connectionId);
        NSDictionary message = new NSDictionary();
        message.put("__selector", selector);
        message.put("__argument", arg);
        // send plist async
        try {
            lockdownStream.writeLockdownMessage(message);
        } catch (IOException e) {
            logger.error("Could not write lockdown load message");
        }

    }

    private void handleReceive(NSDictionary plist) {
        String selector = plist.get("__selector").toString();
        NSDictionary argument = (NSDictionary) plist.get("__argument");
        receiveHandlers(selector, argument);
    }

    // new thread?
    private NSDictionary receiveMessage() {
        while (true) {
            NSDictionary response;
            try {
                response = lockdownStream.readLockdownResponse();
                return response;
            } catch (IOException  | LockdownException e) {
                logger.error("Could not read data from lockdown",e);
            }
        }
    }

    private void receiveHandlers(String msg, NSDictionary arg) {
        switch (msg) {
            case "_rpc_reportCurrentState":
                handleReportCurrentState(arg);
                break;
            case "_rpc_reportConnectedApplicationList":
                handleReportConnectedApplicationList(arg);
                break;
            case "_rpc_reportConnectedDriverList":
                handleReportConnectedDriverList(arg);
                break;
            case "_rpc_applicationSentListing":
                handleApplicationSentListing(arg);
                break;
            case "_rpc_applicationUpdated":
                handleApplicationUpdated(arg);
                break;
            case "_rpc_applicationConnected":
                handleApplicationConnected(arg);
                break;
            case "_rpc_applicationSentData":
                handleApplicationSentData(arg);
                break;
            case "_rpc_applicationDisconnected":
                handleApplicationDisconnected(arg);
                break;
            default:
                logger.warn("Unknown message to handle : {}", msg);
        }
    }

    private void handleApplicationUpdated(NSDictionary arg) {
        Application app = Application.fromApplicationDictionary(arg);
        connectedApplication.put(app.id, app);
    }

    private void handleApplicationConnected(NSDictionary arg) {
        handleApplicationUpdated(arg);
    }

    private void handleApplicationSentListing(NSDictionary arg) {
        String appKey = arg.get(APPLICATION_IDENTIFIER_KEY).toString();
        NSDictionary items = (NSDictionary) arg.get("WIRListingKey");

        if (applicationPages.containsKey(appKey)) {
            for (String id : items.allKeys()) {
                NSDictionary page = (NSDictionary) items.get(id);
                if (applicationPages.get(appKey).containsKey(id)) {
                    applicationPages.get(appKey).get(id).update(page);
                } else {
                    HashMap<String, Page> m1 = new HashMap<>();
                    m1.put(id, Page.fromPageDictionary(page));
                    applicationPages.put(appKey, m1);
                }
            }
        } else {
            HashMap<String, Page> pages = new HashMap<>();
            for (String id : items.allKeys()) {
                NSDictionary page = (NSDictionary) items.get(id);
                pages.put(id, Page.fromPageDictionary(page));
            }
            applicationPages.put(appKey, pages);
        }
    }

    private void handleReportCurrentState(NSDictionary arg) {
        this.state = AutomationAvailability.valueOf(arg.get("WIRAutomationAvailabilityKey").toString());
    }

    private void handleReportConnectedApplicationList(NSDictionary arg) {
        connectedApplication = new HashMap<>();
        NSDictionary items = (NSDictionary) arg.get("WIRApplicationDictionaryKey");
        for (String key : items.allKeys()) {
            NSDictionary v = (NSDictionary) items.get(key);
            Application app = Application.fromApplicationDictionary(v);
            connectedApplication.put(key, app);
        }
    }

    private void handleReportConnectedDriverList(NSDictionary args) {
        logger.info("handleReportConnectedDriverList with args {}", args);
    }

    private void handleApplicationDisconnected(NSDictionary arg) {
        String appId = arg.get(APPLICATION_IDENTIFIER_KEY).toString();
        connectedApplication.remove(appId);
        applicationPages.remove(appId);
    }


    private void handleApplicationSentData(NSDictionary arg) {
        NSDictionary reponse = (NSDictionary) arg.get("WIRMessageDataKey");

        NSObject id = reponse.get("id");
        if (null != id) {
            String key = id.toString();
            wirMessageResults.put(key, reponse);
        } else {
            wirEvents.add(reponse);
        }
    }

    private void forwardGetListing(String appId) {
        logger.info("Listing app with id = {}", appId);
        NSDictionary argument = new NSDictionary();
        argument.put(APPLICATION_IDENTIFIER_KEY, appId);
        sendMessage("_rpc_forwardGetListing", argument);
    }

    private void requestApplicationLaunch(String bundleId) {
        NSDictionary message = new NSDictionary();
        message.put("WIRApplicationBundleIdentifierKey", bundleId);
        sendMessage("_rpc_requestApplicationLaunch:", message);
    }

    private void forwardAutomationSessionRequest(String sessionId, String appId) {
        NSDictionary message = new NSDictionary();
        message.put(APPLICATION_IDENTIFIER_KEY, appId);
        message.put("WIRSessionIdentifierKey", sessionId);
        NSDictionary key = new NSDictionary();
        key.put("org.webkit.webdriver.webrtc.allow-insecure-media-capture", new NSNumber(true));
        key.put("org.webkit.webdriver.webrtc.suppress-ice-candidate-filtering", new NSNumber(false));
        message.put("WIRSessionCapabilitiesKey", key);

        sendMessage("_rpc_forwardAutomationSessionRequest:", message);
    }

    private void forwardSocketSetup(String sessionId, String appId, int pageId, boolean pause) {
        NSDictionary message = new NSDictionary();
        message.put(APPLICATION_IDENTIFIER_KEY, appId);
        message.put(PAGE_IDENTIFIER_KEY, new NSNumber(pageId));
        message.put("WIRSenderKey", sessionId);

        if (!pause) {
            message.put("", new NSNumber(false));
        }
        sendMessage("_rpc_forwardSocketSetup", message);
    }

    private void forwardSocketData(String sessionId, String appId, int pageId, NSDictionary data) {
        NSDictionary message = new NSDictionary();
        message.put(APPLICATION_IDENTIFIER_KEY, appId);
        message.put(PAGE_IDENTIFIER_KEY, new NSNumber(pageId));
        message.put("WIRSessionIdentifierKey", sessionId);
//        TBD need change data to json String

        message.put("WIRSocketDataKey", data);
        sendMessage("_rpc_forwardSocketData", message);
    }

    public void forwardIndicateWebView(String appId, String pageId, boolean enable) {
        NSDictionary message = new NSDictionary();
        message.put(APPLICATION_IDENTIFIER_KEY, appId);
        message.put(PAGE_IDENTIFIER_KEY, pageId);
        message.put("WIRIndicateEnabledKey", new NSNumber(enable));
        sendMessage("_rpc_forwardIndicateWebView", message);
    }

    public Page pageByAutomationSession(String sessionId) {
        for (Map.Entry<String, HashMap<String, Page>> entry : applicationPages.entrySet()) {
            for (Page page : entry.getValue().values()) {
                if (page.getType().equals(WirTypes.AUTOMATION) && page.getAutomationSessionId().equalsIgnoreCase(sessionId)) {
                    return page;
                }
            }
        }
        return null;
    }

    private Page waitForPage(String sessionId) {
        while (true) {
            for (Map<String, Page> pages : applicationPages.values()) {
                for (Page page : pages.values()) {
                    if (page.getType() == WirTypes.AUTOMATION && page.getAutomationSessionId().equalsIgnoreCase(sessionId)) {
                        return page;
                    }
                }
            }
        }
    }

    private Application waitForApplication(String bundleId, String appId) {
        while (true) {
            for (Application application : connectedApplication.values()) {
                if (!bundleId.isEmpty() && application.bundle.equalsIgnoreCase(bundleId)) {
                    return application;
                }
                if (!appId.isEmpty() && application.id.equalsIgnoreCase(appId)) {
                    return application;
                }
            }
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

}

