package com.xiao.ios.lockdown.lockdownService.mdm;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;

import java.util.List;

public class CloudConfiguration {
    public static String Key = "CloudConfiguration";
    public boolean IsMDMUnremovable;
    public boolean IsMandatory;

    public List<String> SkipSetup;
    public boolean AllowPairing;
    public boolean CloudConfigurationUIComplete;

    public int ConfigurationSource;
    public boolean ConfigurationWasApplied;
    public boolean IsSupervised;
    public boolean PostSetupProfileWasInstalled;

    public CloudConfiguration(){};
    public CloudConfiguration(NSDictionary dictionary) {
        this.IsSupervised = ((NSNumber)dictionary.get("IsSupervised")).boolValue();
        this.AllowPairing = ((NSNumber)dictionary.get("AllowPairing")).boolValue();
        this.CloudConfigurationUIComplete = ((NSNumber)dictionary.get("CloudConfigurationUIComplete")).boolValue();
        this.ConfigurationSource = ((NSNumber)dictionary.get("ConfigurationSource")).intValue();
        this.PostSetupProfileWasInstalled = ((NSNumber)dictionary.get("PostSetupProfileWasInstalled")).boolValue();
    }

    NSDictionary getNSDictionary() {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("IsMDMUnremovable",new NSNumber(IsMDMUnremovable));
        dictionary.put("IsMandatory",new NSNumber(IsMandatory));
        dictionary.put("AllowPairing",new NSNumber(AllowPairing));
        NSArray array = new NSArray();
        for (String string : SkipSetup){
//            array.add(new NSString(string));
        }
        dictionary.put("SkipSetup",array);
        return dictionary;
    }
}

