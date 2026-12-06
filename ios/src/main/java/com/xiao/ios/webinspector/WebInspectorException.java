package com.xiao.ios.webinspector;

import com.google.gson.JsonObject;
import java.io.IOException;

public class WebInspectorException extends IOException {
    private final JsonObject protocolError;

    public WebInspectorException(String message) {
        super(message);
        protocolError = null;
    }

    public WebInspectorException(JsonObject error) {
        super(error.toString());
        protocolError = error.deepCopy();
    }

    public JsonObject protocolError() {
        return protocolError == null ? null : protocolError.deepCopy();
    }
}
