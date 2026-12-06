package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum WirTypes {
    AUTOMATION("WIRTypeAutomation"),
    ITML ("WIRTypeITML"),
    JAVASCRIPT("WIRTypeJavaScript"),
    PAGE ("WIRTypePage"),
    SERVICE_WORKER ("WIRTypeServiceWorker"),
    WEB ("WIRTypeWeb"),
    WEB_PAGE ("WIRTypeWebPage"),
    AUTOMATICALLY_PAUSE ("WIRAutomaticallyPause");


    private final String type;

    WirTypes(String type) {
        this.type = type;
    }

    /* (non-Javadoc)
     * @see java.lang.Enum#toString()
     */
    @Override
    public String toString() {
        return type;
    }
}
