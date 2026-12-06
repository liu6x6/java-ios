package com.xiao.ios.remote.goUtils;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.remote.py3utils.Py3ClientHttpRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RSDDeviceTestHelper {

    public enum Client {
        go,
        py3
    }

    // by default we are using go
   private Client client = Client.py3;
   private static RSDDeviceTestHelper instance ;
   private static final Logger logger = LoggerFactory.getLogger(RSDDeviceTestHelper.class);

    public void setClient(Client c) {
        this.client = c;
    }

    public static RSDDeviceTestHelper getSharedinstance() {
        if (instance == null) {
            instance = new RSDDeviceTestHelper();
        }

        return instance;
    }


    public static RsdDevice prepareRSDDevice(String deviceUUID) throws Exception {

        String uuid =  deviceUUID;
        RsdDevice rsdDevice = new RsdDevice("", uuid);


        if (RSDDeviceTestHelper.getSharedinstance().client == Client.go) {
            TunnelInfo info = GoClientHttpRequest.getInfo(uuid);


            assert info != null;
            rsdDevice.tunnelAddress = info.address;
            rsdDevice.tunnelPort = info.rsdPort;


        } else  {
            TunnelInfo info = Py3ClientHttpRequest.getInfo(uuid);

            assert info != null;
            rsdDevice.tunnelAddress = info.address;
            rsdDevice.tunnelPort = info.rsdPort;

        }

        rsdDevice.connectTrustedRsd();
        Entrance.updateDeviceManager(uuid, rsdDevice);

        // if we need test , we just need start go
        return rsdDevice;


    }


}
