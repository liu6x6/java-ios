package com.xiao.ios.lockdown.lockdownService.webinspector;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSObject;
import com.xiao.ios.lockdown.lockdownService.webinspector.utils.WirTypes;

public class Page {

    private int id;
    private WirTypes type;
    private String webUrl = "";
    private String webTitle = "";
    private boolean automationIsPairedKey = false;
    private String automationName = "";
    private String automationVersion = "";
    private String automationSessionId = "";
    private String automationConnectionId = "";



    public Page(int id, String type) {
        this.id = id;
        this.type = WirTypes.valueOf(type);
    }

    public int getId() {
        return id;
    }

    public WirTypes getType() {
        return type;
    }

    public String getWebUrl() {
        return webUrl;
    }

    public String getWebTitle() {
        return webTitle;
    }

    public boolean isAutomationIsPairedKey() {
        return automationIsPairedKey;
    }

    public String getAutomationName() {
        return automationName;
    }

    public String getAutomationVersion() {
        return automationVersion;
    }

    public String getAutomationSessionId() {
        return automationSessionId;
    }

    public String getAutomationConnectionId() {
        return automationConnectionId;
    }

    public static Page fromPageDictionary(NSDictionary dict) {
        int id = ((NSNumber) dict.get("WIRPageIdentifierKey")).intValue();
        String type = dict.get("WIRTypeKey").toString();

        String title = dict.get("WIRTitleKey").toString();
        String url = dict.get("WIRURLKey").toString();
        Page p = new Page(id, type);
        if (p.type == WirTypes.WEB || p.type == WirTypes.WEB_PAGE) {
            p.webTitle = title;
            p.webUrl = url;
        }
        if (p.type == WirTypes.AUTOMATION) {
            p.automationIsPairedKey = ((NSNumber) dict.get("WIRAutomationTargetIsPairedKey")).boolValue();
            p.automationName = dict.get("WIRAutomationTargetNameKey").toString();
            p.automationVersion = dict.get("WIRAutomationTargetVersionKey").toString();
            p.automationSessionId = dict.get("WIRSessionIdentifierKey").toString();
            NSObject object = dict.get("WIRConnectionIdentifierKey");
            if (null != object) {
                p.automationConnectionId = object.toString();
            }
        }
        return p;
    }

    public void update(NSDictionary dictionary) {
        Page page = Page.fromPageDictionary(dictionary);
        this.id = page.id;
        this.type = page.type;
        if (null != page.webUrl) {
            this.webUrl = page.webUrl;
        }
        if (null != page.webTitle) {
            this.webTitle = page.webTitle;
        }
        if (null != page.webTitle) {
            this.webTitle = page.webTitle;
        }

        this.automationIsPairedKey = page.automationIsPairedKey;

        if (null != page.automationName) {
            this.automationName = page.automationName;
        }

        if (null != page.automationVersion) {
            this.automationVersion = page.automationVersion;
        }

        if (null != page.automationSessionId) {
            this.automationSessionId = page.automationSessionId;
        }

        if (null != page.automationConnectionId) {
            this.automationConnectionId = page.automationConnectionId;
        }
    }

    @Override
    public String toString() {

        return "Page {" +
                "id=" + id +
                ", type=" + type +
                ", web_url='" + webUrl + '\'' +
                ", web_title='" + webTitle + '\'' +
                ", automation_is_paired_key=" + automationIsPairedKey +
                ", automation_name='" + automationName + '\'' +
                ", automation_version='" + automationVersion + '\'' +
                ", automation_session_id='" + automationSessionId + '\'' +
                ", automation_connection_id='" + automationConnectionId + '\'' +
                '}';
    }
}
