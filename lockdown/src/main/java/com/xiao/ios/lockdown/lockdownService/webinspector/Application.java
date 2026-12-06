package com.xiao.ios.lockdown.lockdownService.webinspector;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.lockdownService.webinspector.utils.AutomationAvailability;

public class Application {

    private static final String WIR_APPLICATION_NAME_KEY = "WIRApplicationNameKey";

    public final String id;
    public final String bundle;
    public final int pid;
    public final String name;
    public final AutomationAvailability availability;
    int active;
    boolean proxy;
    boolean ready;
    String host;

    public Application(String id, String bundle, int pid, String name, AutomationAvailability availability, int active, boolean proxy, boolean ready, String host) {
        this.id = id;
        this.bundle = bundle;
        this.pid = pid;
        this.name = name;
        this.availability = availability;
        this.active = active;
        this.proxy = proxy;
        this.ready = ready;
        this.host = host;
    }


    public static Application fromApplicationDictionary(NSDictionary dictionary) {

        String lastKey = dictionary.get(WIR_APPLICATION_NAME_KEY) == null ? "" : dictionary.get(WIR_APPLICATION_NAME_KEY).toString();
        return new Application(dictionary.get("WIRApplicationIdentifierKey").toString(),
                dictionary.get("WIRApplicationBundleIdentifierKey").toString(),
                keyToPid(dictionary.get("WIRApplicationIdentifierKey").toString()),
                dictionary.get(WIR_APPLICATION_NAME_KEY).toString(),
                AutomationAvailability.valueOf(dictionary.get("WIRAutomationAvailabilityKey").toString()),
                ((NSNumber) dictionary.get("WIRIsApplicationActiveKey")).intValue(),
                ((NSNumber) dictionary.get("WIRIsApplicationProxyKey")).boolValue(),
                ((NSNumber) dictionary.get("WIRIsApplicationReadyKey")).boolValue(),
                lastKey);
    }

    public static int keyToPid(String key) {
        String key1 = key.split(":")[1];
        return Integer.parseInt(key1);
    }
}
