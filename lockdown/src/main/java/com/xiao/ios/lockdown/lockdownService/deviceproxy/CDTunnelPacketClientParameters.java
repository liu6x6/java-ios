package com.xiao.ios.lockdown.lockdownService.deviceproxy;

import java.util.Map;

public class CDTunnelPacketClientParameters {
    private String address;
    private String netmask;
    public String getAddress() {
        return address;
    }

    public String getNetmask() {
        return netmask;
    }

    public int getMtu() {
        return mtu;
    }

    private  int mtu;

    public CDTunnelPacketClientParameters(int mtu,String address,String netmask) {
        this.mtu = mtu;
        this.address = address;
        this.netmask = netmask;
    }

    public static CDTunnelPacketClientParameters createFromMap(Map<String, Object> map) {
        int mtu = ((Double)map.get("mtu")).intValue();
        String address = map.get("address").toString();
        String netmask = map.get("netmask").toString();

        return new CDTunnelPacketClientParameters(mtu,address,netmask);
    }

    @Override
    public String toString() {
        return "CDTunnelPacketClientParameters{" +
                "address='" + address + '\'' +
                ", netmask='" + netmask + '\'' +
                ", mtu=" + mtu +
                '}';
    }
}
