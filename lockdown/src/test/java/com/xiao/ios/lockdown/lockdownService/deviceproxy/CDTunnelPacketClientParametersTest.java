package com.xiao.ios.lockdown.lockdownService.deviceproxy;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

public class CDTunnelPacketClientParametersTest {

    /*
{
        "type": "serverHandshakeResponse",
        "clientParameters": {
        "mtu": 16000,
        "address": "fd0c:5d43:1e95::2",
        "netmask": "ffff:ffff:ffff:ffff::"
        },
        "serverAddress": "fd0c:5d43:1e95::1",
        "serverRSDPort": 49846
        }
 */
    @Test
    public void test_create() {
        int mtu = 16000;
        String address = "fd0c:5d43:1e95::2";
        String netmask = "ffff:ffff:ffff:ffff::";
        Map<String,Object> map = new HashMap<>();
        map.put("mtu",new Double(mtu));
        map.put("address",address);
        map.put("netmask",netmask);

        CDTunnelPacketClientParameters packetClientParameters = CDTunnelPacketClientParameters.createFromMap(map);

        Assert.assertEquals(mtu,packetClientParameters.getMtu());
        Assert.assertEquals(address,packetClientParameters.getAddress());
        Assert.assertEquals(netmask,packetClientParameters.getNetmask());



    }
}
