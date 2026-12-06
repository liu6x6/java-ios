package com.xiao.ios.remote.services;

import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.services.RemoteServiceDiscoveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;

public class CoreDeviceService extends RemoteService {
    private static final Logger logger = LoggerFactory.getLogger(CoreDeviceService.class);

    public CoreDeviceService(String serverName, RemoteServiceDiscoveryService rsd) throws IOException {
        super(serverName, rsd);

    }

    public Map<String,Object> invoke( String feature, Map<String,Object> input) throws XPCException, InterruptedException {
        Map<String,Object> request = CoreDeviceService.buildRequest(feature,input);

        logger.info("request = \n{}",request);
        var response = service.sendAndReceive(request);
        var output = response.get("CoreDevice.output");
        if (output == null ) {
            logger.error("output is null. response = {}",response);
        }
        return response;

    }

    public static Map<String,Object> buildRequest( String feature, Map<String,Object> input) {

        UUID uuid = UUID.randomUUID();
        List<Long> data = List.of();

        return  Map.of(
                "CoreDevice.CoreDeviceDDIProtocolVersion",0,
                "CoreDevice.action",new HashMap<>(),
                "CoreDevice.coreDeviceVersion",  Map.of(
                    "components", data,
                     "originalComponentsCount", 0,
                    "stringValue",           "348.1"
                    ),
            "CoreDevice.deviceIdentifier",     UUID.randomUUID().toString(), // deviceId is also uuid
                "CoreDevice.featureIdentifier",   feature,
                "CoreDevice.input",                input,
                "CoreDevice.invocationIdentifier", uuid.toString()
                );

    }

    public static Map<String,Object> buildRequest( String feature, Map<String,Object> input,String deviceId,String invocationIdentifier) {

        List<Long> data = List.of();

        return  Map.of(
                "CoreDevice.CoreDeviceDDIProtocolVersion",0,
                "CoreDevice.action",Map.of(),
                "CoreDevice.coreDeviceVersion",  Map.of(
                        "components", data,
                        "originalComponentsCount", 0,
                        "stringValue",           "348.1"
                ),
                "CoreDevice.deviceIdentifier",     deviceId,
                "CoreDevice.featureIdentifier",   feature,
                "CoreDevice.input",                input,
                "CoreDevice.invocationIdentifier", invocationIdentifier
        );

    }

    // for test only
    public static Map<String,Object> buildRequest1() {

        List<Long> data = List.of();

        return  Map.of(
                "CoreDevice.coreDeviceVersion",  Map.of(
                        "components", data
//                        "originalComponentsCount", 0,
//                        "stringValue",           "348.1"
                )

        );

    }

}
