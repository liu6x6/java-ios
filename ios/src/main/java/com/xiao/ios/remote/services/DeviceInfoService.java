package com.xiao.ios.remote.services;

import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;

public class DeviceInfoService extends CoreDeviceService {
    private static final Logger logger = LoggerFactory.getLogger(DeviceInfoService.class);

    private static final String ServerName = "com.apple.coredevice.deviceinfo";
    public static final String Feature_GetDispalyInfo = "com.apple.coredevice.feature.getdisplayinfo";
    public static final String Feature_GetDeviceInfo = "com.apple.coredevice.feature.getdeviceinfo";
    public static final String Feature_Querymobilegestalt = "com.apple.coredevice.feature.querymobilegestalt";
    public static final String Feature_Getlockstate = "com.apple.coredevice.feature.getlockstate";



    public DeviceInfoService(RsdDevice rsdDevice) throws IOException {
        super(ServerName,rsdDevice.trustedRsd);
        this.rsdDevice = rsdDevice;
        this.deviceId = rsdDevice.deviceUDID;

    }

    // XPCConnection handshake called by netty
    public void handshake() throws XPCException {
        service.handshake();
    }

    public Map getDisplayInfo() throws XPCException, InterruptedException {


//        Map request =  CoreDeviceService.buildRequest(deviceId,Feature_GetDispalyInfo,new HashMap<>());
//        logger.info("request = {}",request);
//        HashMap response = service.sendAndReceive(request);

        Map<String,Object> response= invoke(Feature_GetDispalyInfo,Map.of());

        logger.info("getDisplayInfo response = {}",response);
        return response;

    }

    public Map getDeviceInfo() throws XPCException, InterruptedException {

        Map<String,Object> response= invoke(Feature_GetDeviceInfo,Map.of());

        logger.info("getDeviceInfo response = {}",response);
        return response;

    }

    public Map querymobilegestalt() throws XPCException, InterruptedException {

        Map<String,Object> response= invoke(Feature_Querymobilegestalt,Map.of());

        logger.info("querymobilegestalt response = {}",response);
        return response;

    }

    public Map getlockstate() throws XPCException, InterruptedException {

        Map<String,Object> response= invoke(Feature_Getlockstate,Map.of());

        logger.info("getlockstate response = {}",response);
        return response;

    }


}
