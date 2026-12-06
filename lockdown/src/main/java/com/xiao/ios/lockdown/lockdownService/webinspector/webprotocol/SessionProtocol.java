package com.xiao.ios.lockdown.lockdownService.webinspector.webprotocol;

import com.dd.plist.NSDictionary;
import com.xiao.ios.util.PlistUtils;
import com.xiao.ios.lockdown.lockdownService.webinspector.Page;
import com.xiao.ios.lockdown.lockdownService.webinspector.Application;
import com.xiao.ios.lockdown.lockdownService.webinspector.WebInspectorException;
import com.xiao.ios.lockdown.lockdownService.webinspector.WebinspectorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;


public class SessionProtocol {

    private static final Logger logger = LoggerFactory.getLogger(SessionProtocol.class);

    private Application app;
    private Page page;
    private WebinspectorService inspector;
    private String id;
    private String methodPrefix;
    private int wirMessagesId;

    public SessionProtocol(WebinspectorService webinspectorService, String id, Application app, Page page, String methodPrefix) {
        this.app = app;
        this.page = page;
        this.inspector = webinspectorService;
        this.id = id;
        this.methodPrefix = Objects.requireNonNullElse(methodPrefix, "Automation");
        wirMessagesId = 1;
    }

    public SessionProtocol(WebinspectorService webinspectorService, String id, Application app, Page page) {
        new SessionProtocol(webinspectorService, id, app, page,"Automation");
    }

    public String getId() {
        return this.id;
    }

    public int sendCommand(String method, Object ... args) {
        logger.info("Sending command {}", args);
        int messageId = this.wirMessagesId;
        this.wirMessagesId ++;

        NSDictionary data = new NSDictionary();
        data.put("method", !methodPrefix.isEmpty() ? methodPrefix + "." + method : method);
        inspector.sendSocketData(id, app.id, page.getId(), data);

        return messageId;
    }

    public String getResponse(int messageId) throws WebInspectorException {
        NSDictionary response = waitForMessage(messageId);
        if (response.containsKey("result")) {
            return PlistUtils.toDisplayString(response.get("result"));
        } else if(response.containsKey("error")) {
            throw new WebInspectorException("get error message from WebInspector Lockdown");
        }
        throw new WebInspectorException("WebInspectorException error");
    }

    public void sendReceive(String method, boolean wait, Object ...args) throws WebInspectorException {
        int wirId = sendCommand(method, args);
        if (wait) {
            String response = getResponse(wirId);
            logger.info("Got response {}", response);
        }
    }

    public NSDictionary waitForMessage(int id) {
        Map<String, NSDictionary> results = inspector.wirMessageResults;
        while (!results.containsKey(String.valueOf(id))) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            results = inspector.wirMessageResults;
        }
        return results.get(String.valueOf(id));
    }

    public Map<String,String> createBrowsingContext() {
        return new HashMap<>();
    }

    public List<String> getBrowsingContexts() {
        return new LinkedList<>();
    }

    public void  closeBrowsingContext(String handle) { // init method
    }


    public Map<String, Object> evaluateJavaScriptFunction(Map<String, Object> params) {
        return params;
    }

}
