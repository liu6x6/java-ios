package com.xiao.ios.lockdown.lockdownService.webinspector.webprotocol;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AutomationSession {

    private static final Logger logger = LoggerFactory.getLogger(AutomationSession.class);

    private final SessionProtocol protocol;
    private String topLevelHandle;
    private String currentHandle;
    private String currentParentHandle;
    private int implicitWaitTimeout;
    private int pageLoadTimeout;
    private int scriptTimeout;

    public AutomationSession(SessionProtocol protocol) {
        this.protocol = protocol;
        topLevelHandle = "";
        currentHandle = "";
        currentParentHandle = "";
        implicitWaitTimeout = 0;
        pageLoadTimeout = 3000000;
        scriptTimeout = -1;
    }

    public String getId() {
        return this.protocol.getId();
    }

    public void startSession() {
        String topHandle = this.protocol.createBrowsingContext().get("handle");
        switchToTopLevelBrowsingContext(topHandle);
    }

    public void stopSession() {
        topLevelHandle = "";
        currentHandle = "";
        currentParentHandle = "";
    }

    public void createWindow() { // init method
        logger.info("{}, {}, {}", this.currentParentHandle, this.implicitWaitTimeout, this.pageLoadTimeout);
    }

    public void switchToTopLevelBrowsingContext(String handle) {
        this.topLevelHandle = handle;
        currentHandle = "";
        currentParentHandle = "";
    }

    public List<String> getWindowHandles() {
        return this.protocol.getBrowsingContexts();
    }

    public String executeScript(String script, boolean async, Object ...args) {
        logger.info("Executing script with {}", args);
        HashMap<String, Object> parameters = new HashMap<>();
        parameters.put("browsingContextHandle", topLevelHandle);
        String function = "function(){\\n" + script + "\\n}";
        parameters.put("function",function);
        String arguments = ""; // TBD
        parameters.put("arguments",arguments);

        if (!currentHandle.isEmpty()) {
            parameters.put("frameHandle", currentHandle);
        }
        if (async) {
            parameters.put("expectsImplicitCallbackArgument",true);
        }
        if (scriptTimeout != -1) {
            parameters.put("callbackTimeout", scriptTimeout);
        }
        Map<String, Object> result = protocol.evaluateJavaScriptFunction(parameters);
        return (String) result.get("result");
    }
}
