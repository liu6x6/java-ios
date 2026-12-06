package com.xiao.ios.lockdown.lockdownService.webinspector.utils;

public enum AutomationAvailability {
    NOT_AVAILABLE("WIRAutomationAvailabilityNotAvailable"),
    AVAILABLE("WIRAutomationAvailabilityAvailable"),
    UNKNOWN("WIRAutomationAvailabilityUnknown");

    private final String type;

    AutomationAvailability(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return  this.type;
    }
}
