package com.xiao.idb.utils.goUtils;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.idb.utils.py3utils.Py3ClientHttpRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class RSDDeviceStartHelper {

    public enum Client {
        go,
        py3
    }

   private Client client = Client.go;
   private static RSDDeviceStartHelper instance ;
   private static final Logger logger = LoggerFactory.getLogger(RSDDeviceStartHelper.class);

    public void setClient(Client c) {
        this.client = c;
    }

    public static RSDDeviceStartHelper getSharedinstance() {
        if (instance == null) {
            instance = new RSDDeviceStartHelper();
        }

        return instance;
    }


    public static RsdDevice prepareRSDDevice(String deviceUUID) throws IOException, InterruptedException {

        String uuid = deviceUUID;
        RsdDevice rsdDevice = new RsdDevice("", uuid);


        if (RSDDeviceStartHelper.getSharedinstance().client == Client.go) {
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

        return rsdDevice;
    }


}
