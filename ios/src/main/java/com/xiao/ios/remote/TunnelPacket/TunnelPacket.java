package com.xiao.ios.remote.TunnelPacket;

public class TunnelPacket {

    private TunnelPacket() { // Utility
    }

    private static final byte[] magic = "CDTunnel".getBytes();

    public static byte[] getMagic() {
        return magic;
    }

}
