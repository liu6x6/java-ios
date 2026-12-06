package com.xiao.ios.lockdown.lockdownService.webinspector.webprotocol;

public class InspectorSession {

    private final SessionProtocol protocol;
    private int targetId;
    private int messageId;

    public InspectorSession(SessionProtocol protocol) {
        this.protocol = protocol;
    }

    public InspectorSession(SessionProtocol protocol, int targetId) {
        this.protocol = protocol;
        this.targetId = targetId;
        this.messageId = 1;
    }

    public SessionProtocol getProtocol() {
        return this.protocol;
    }

    public int getTargetId() {
        return this.targetId;
    }

    public int getMessageId() {
        return this.messageId;
    }
}
