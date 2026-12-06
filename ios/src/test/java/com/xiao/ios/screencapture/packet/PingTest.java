package com.xiao.ios.screencapture.packet;

import com.xiao.ios.util.HexDump;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.io.IOException;

public class PingTest {



    private static String pingPacketHexDump = "10000000676e69700000000001000000";
    @Test
    public void testPing() throws IOException {
        String pingString = HexDump.bytesToHex(Ping.NewPingPacketAsBytes());
        Assert.assertEquals(pingPacketHexDump,pingString);

    }
}
