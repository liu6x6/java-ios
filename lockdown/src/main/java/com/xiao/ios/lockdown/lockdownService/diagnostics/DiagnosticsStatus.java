package com.xiao.ios.lockdown.lockdownService.diagnostics;

public enum DiagnosticsStatus {
    SUCCESS("Success"),
    FAILURE("Failure"),
    UNKNOWN_REQUEST("UnknownRequest");

    private final String value;

    DiagnosticsStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
