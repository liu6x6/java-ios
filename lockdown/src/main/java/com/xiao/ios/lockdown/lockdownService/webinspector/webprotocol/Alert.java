package com.xiao.ios.lockdown.lockdownService.webinspector.webprotocol;

public class Alert {

    private Alert() { // Utility
    }

    private AutomationSession session;

    public Alert(AutomationSession session) {
        this.session = session;
    }

    public void accept() { // init method
    }

    public void dismiss() { // init method
    }

    public void sendKeys(String text) { // init method
    }

    public String getText() {
        return session.getId();
    }
}
