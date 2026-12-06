package com.xiao.ios.lockdown.lockdownService.mdm;

import com.dd.plist.NSDictionary;

public class SetCloudConfigurationRequest extends MdmRequest {

    public CloudConfiguration cloudConfiguration;

    public SetCloudConfigurationRequest(){
        super();
        setRequestType("SetCloudConfiguration");
    }

    @Override
    public NSDictionary toNSDictionary() {
        NSDictionary dictionary = new NSDictionary();
        dictionary.put("requestType",requestType);
        if (null != cloudConfiguration) {
            dictionary.put(CloudConfiguration.Key,cloudConfiguration.getNSDictionary());

        }
        return dictionary;
    }
}
