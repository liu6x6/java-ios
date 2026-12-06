package com.xiao.ios.webinspector;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;
import com.dd.plist.NSString;
import java.io.IOException;

public record Target(Application application, Page page) {
    public String id() {
        return application.id() + ":" + page.id();
    }

    public record Application(String id, String bundleId, String name, String automationAvailability) {
        static Application parse(NSDictionary value) throws IOException {
            return new Application(requiredString(value, "WIRApplicationIdentifierKey"),
                    string(value, "WIRApplicationBundleIdentifierKey"), string(value, "WIRApplicationNameKey"),
                    string(value, "WIRAutomationAvailabilityKey"));
        }
    }

    public record Page(int id, String type, String title, String url, String connectionId,
                       String automationSessionId, String automationConnectionId) {
        public boolean isJavaScript() {
            return "WIRTypeJavaScript".equals(type);
        }

        public boolean isAutomation() {
            return "WIRTypeAutomation".equals(type);
        }

        static Page parse(NSDictionary value) throws IOException {
            if (!(value.get("WIRPageIdentifierKey") instanceof NSNumber id) || id.longValue() < 0
                    || id.longValue() > Integer.MAX_VALUE) throw new IOException("Invalid WebInspector page ID");
            String connection = string(value, "WIRConnectionIdentifierKey");
            return new Page(id.intValue(), requiredString(value, "WIRTypeKey"), string(value, "WIRTitleKey"),
                    string(value, "WIRURLKey"), connection, string(value, "WIRSessionIdentifierKey"),
                    connection);
        }
    }

    static String string(NSDictionary value, String key) throws IOException {
        NSObject field = value.get(key);
        if (field == null) return "";
        if (field instanceof NSString text) return text.getContent();
        throw new IOException("Expected WebInspector string: " + key);
    }

    static String requiredString(NSDictionary value, String key) throws IOException {
        String text = string(value, key);
        if (text.isEmpty()) throw new IOException("Missing WebInspector field: " + key);
        return text;
    }
}
