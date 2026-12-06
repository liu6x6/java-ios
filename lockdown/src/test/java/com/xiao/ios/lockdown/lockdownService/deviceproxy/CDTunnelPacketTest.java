package com.xiao.ios.lockdown.lockdownService.deviceproxy;

import com.xiao.ios.util.HexDump;
import org.testng.annotations.Test;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.FilterInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import static org.testng.Assert.*;

public class CDTunnelPacketTest {
    private static final byte[] MAGIC = "CDTunnel".getBytes(StandardCharsets.UTF_8);

    @Test
    public void readsFragmentedHandshakeWithoutConsumingTunnelData() throws IOException {
        byte[] body = new byte[40000];
        new java.util.Random(1).nextBytes(body);
        byte[] packet = new CDTunnelPacket(body).getBytes();
        ByteArrayInputStream input = new ByteArrayInputStream(
                java.util.Arrays.copyOf(packet, packet.length + 40));
        try (FilterInputStream fragmented = new FilterInputStream(input) {
            @Override public int read(byte[] bytes, int offset, int length) {
                return input.read(bytes, offset, Math.min(length, 3));
            }
        }) {
            assertEquals(CDTunnelPacket.read(fragmented).getBody(), body);
            assertEquals(input.available(), 40);
            assertEquals(CDTunnelPacket.parse(packet).getBody(), body);
        }
    }

    @Test
    public void rejectsTruncatedOrInvalidHandshake() {
        assertThrows(EOFException.class, () -> CDTunnelPacket.read(new ByteArrayInputStream(new byte[9])));
        assertThrows(IOException.class, () -> CDTunnelPacket.read(new ByteArrayInputStream(new byte[10])));
        byte[] packet = new CDTunnelPacket(new byte[20]).getBytes();
        assertThrows(EOFException.class, () -> CDTunnelPacket.read(new ByteArrayInputStream(
                java.util.Arrays.copyOf(packet, packet.length - 1))));
    }

    @Test
    public static void test_createPacket_from_map() throws IOException {
        byte[] magic = MAGIC;

        var map = new HashMap<String,Object>();
        map.put("type","clientHandshakeRequest");
        map.put("mtu",16000);

        CDTunnelPacket packet = new CDTunnelPacket( null);
        packet.setBodyFromMap(map);

        // Convert the packet to bytes
        byte[] packetBytes = new byte[magic.length + 2 + packet.getBody().length];
        System.arraycopy(magic, 0, packetBytes, 0, magic.length);
        ByteBuffer.wrap(packetBytes, magic.length, 2).putShort((short) packet.getBody().length);
        System.arraycopy(packet.getBody(), 0, packetBytes, magic.length + 2, packet.getBody().length);

        System.out.println("finally Data = \n" + HexDump.hexDump2(packetBytes));

        CDTunnelPacket parsedPacket = CDTunnelPacket.parse(packetBytes);

        // Print the parsed packet
        System.out.println("Parsed magic: " + new String(MAGIC, StandardCharsets.UTF_8));
        System.out.println("Parsed body: " + new String(parsedPacket.getBody(), StandardCharsets.UTF_8));
    }

    @Test
    public static void test_createPacket_from_json() throws IOException {

        byte[] magic = MAGIC;

        // Example JSON string
        String jsonBody = """
                 {"type": "clientHandshakeRequest", "mtu": 16000}
                """.trim() ;


        // Create a CDTunnelPacket object
        CDTunnelPacket packet = new CDTunnelPacket( null);

        // Set the body from JSON string
        packet.setBodyFromJson(jsonBody);

        // Convert the packet to bytes
        byte[] packetBytes = new byte[magic.length + 2 + packet.getBody().length];
        System.arraycopy(magic, 0, packetBytes, 0, magic.length);
        ByteBuffer.wrap(packetBytes, magic.length, 2).putShort((short) packet.getBody().length);
        System.arraycopy(packet.getBody(), 0, packetBytes, magic.length + 2, packet.getBody().length);

        System.out.println("finally Data = \n" + HexDump.hexDump2(packetBytes));

        // Parse the bytes back to a CDTunnelPacket object
        CDTunnelPacket parsedPacket = CDTunnelPacket.parse(packetBytes);

        // Print the parsed packet
        System.out.println("Parsed magic: " + new String(MAGIC, StandardCharsets.UTF_8));
        System.out.println("Parsed body: " + new String(parsedPacket.getBody(), StandardCharsets.UTF_8));

        byte[] data_resp = {0x43,0x44,0x54,0x75,0x6E,0x6E,0x65,0x6C,0x00,(byte)0xBD,0x7B,0x22,0x63,0x6C,0x69,0x65,0x6E,0x74,0x50,0x61,0x72,0x61,0x6D,0x65,0x74,0x65,0x72,0x73,0x22,0x3A,0x7B,0x22,0x6E,0x65,0x74,0x6D,0x61,0x73,0x6B,0x22,0x3A,0x22,0x66,0x66,0x66,0x66,0x3A,0x66,0x66,0x66,0x66,0x3A,0x66,0x66,0x66,0x66,0x3A,0x66,0x66,0x66,0x66,0x3A,0x3A,0x22,0x2C,0x22,0x6D,0x74,0x75,0x22,0x3A,0x31,0x36,0x30,0x30,0x30,0x2C,0x22,0x61,0x64,0x64,0x72,0x65,0x73,0x73,0x22,0x3A,0x22,0x66,0x64,0x66,0x63,0x3A,0x63,0x39,0x36,0x61,0x3A,0x62,0x39,0x38,0x34,0x3A,0x3A,0x32,0x22,0x7D,0x2C,0x22,0x73,0x65,0x72,0x76,0x65,0x72,0x52,0x53,0x44,0x50,0x6F,0x72,0x74,0x22,0x3A,0x36,0x35,0x33,0x38,0x35,0x2C,0x22,0x73,0x65,0x72,0x76,0x65,0x72,0x41,0x64,0x64,0x72,0x65,0x73,0x73,0x22,0x3A,0x22,0x66,0x64,0x66,0x63,0x3A,0x63,0x39,0x36,0x61,0x3A,0x62,0x39,0x38,0x34,0x3A,0x3A,0x31,0x22,0x2C,0x22,0x74,0x79,0x70,0x65,0x22,0x3A,0x22,0x73,0x65,0x72,0x76,0x65,0x72,0x48,0x61,0x6E,0x64,0x73,0x68,0x61,0x6B,0x65,0x52,0x65,0x73,0x70,0x6F,0x6E,0x73,0x65,0x22,0x7D};
        CDTunnelPacket parsedPacket1 = CDTunnelPacket.parse(data_resp);

        // Print the parsed packet
        System.out.println("Parsed1 magic: " + new String(MAGIC, StandardCharsets.UTF_8));
        System.out.println("Parsed1 body: " + new String(parsedPacket1.getBody(), StandardCharsets.UTF_8));

    }


}
