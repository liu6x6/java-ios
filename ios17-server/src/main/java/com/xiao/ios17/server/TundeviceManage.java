package com.xiao.ios17.server;

 import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TundeviceManage {

    static private TundeviceManage instance = new TundeviceManage();

    private ConcurrentHashMap tundeviceMap;

    private TundeviceManage() {
        tundeviceMap = new ConcurrentHashMap<String,String>();

    }

    public static TundeviceManage getInstance() {
        return instance;
    }


    public Map<String,String> getAllTundevices() {

        return tundeviceMap;
    }

    public void addTundevice(String deviceUdid,String tunDvice) {
        tundeviceMap.put(deviceUdid,tunDvice);
    }

    public String getTundevice(String deviceUdid) {
        return tundeviceMap.get(deviceUdid).toString();
    }

    public boolean isContained(String deviceUdid) {

         return false;
    }

}
