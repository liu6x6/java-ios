package com.xiao.ios.remote.services;

import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class SysDiagnoseResponse extends CoreDeviceService {

    private static final Logger logger = LoggerFactory.getLogger(SysDiagnoseResponse.class);

    private static final String ServerName = "com.apple.coredevice.diagnosticsservice";
    public static final String Feature_Capturesysdiagnose = "com.apple.coredevice.feature.capturesysdiagnose";

    public SysDiagnoseResponse(String serverName, RemoteServiceDiscoveryService rsd) throws IOException {
        super(ServerName, rsd);
    }

    public Map Capturesysdiagnose(boolean isDryRun) throws XPCException, InterruptedException {
        Map<String,Object> input = Map.of(
                "options" , Map.of(
                    "collectFullLogs", true
                ),
                "isDryRun",isDryRun
        );

        var response = invoke(Feature_Capturesysdiagnose, input);
        var file_size = ((Map)response.get("fileTransfer")).get("expectedLength");
        var preferred_filename = response.get("referredFilename");

        //  TBD 
        // start stream 5 to receive file with the size

        return response;

    }


}
