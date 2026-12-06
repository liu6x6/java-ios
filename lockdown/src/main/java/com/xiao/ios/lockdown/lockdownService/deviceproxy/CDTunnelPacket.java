package com.xiao.ios.lockdown.lockdownService.deviceproxy;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

public class CDTunnelPacket {
    private static final byte[] MAGIC = "CDTunnel".getBytes(StandardCharsets.UTF_8);
    private byte[] body;

    private String type;    //always serverHandshakeResponse
    private String serverAddress;
    private int serverRSDPort;
    private CDTunnelPacketClientParameters clientParameters;


    public CDTunnelPacket(byte[] body) {
        this.body = body;
    }

    public static CDTunnelPacket read(InputStream input) throws IOException {
        DataInputStream stream = new DataInputStream(input);
        byte[] header = new byte[MAGIC.length + 2];
        stream.readFully(header);
        if (!Arrays.equals(MAGIC, Arrays.copyOf(header, MAGIC.length))) {
            throw new IOException("Invalid CDTunnel handshake magic");
        }
        int length = Short.toUnsignedInt(ByteBuffer.wrap(header, MAGIC.length, 2).getShort());
        byte[] body = new byte[length];
        stream.readFully(body);
        return new CDTunnelPacket(body);
    }

    public static CDTunnelPacket parse(byte[] data) {
        byte[] body;
        byte[] magic = new byte[MAGIC.length];

        if (data.length < MAGIC.length + 2) {
            throw new IllegalArgumentException("Invalid packet: insufficient data for header");
        }

        // Check if the magic bytes match
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) {
                throw new IllegalArgumentException("Invalid packet: magic bytes do not match");
            }
            magic[i] = data[i];
        }

        // Extract the body
        int bodyLength = Short.toUnsignedInt(ByteBuffer.wrap(data, MAGIC.length, 2).getShort());
        if (data.length < MAGIC.length + 2 + bodyLength) {
            throw new IllegalArgumentException("Invalid packet: insufficient data for body field");
        }
        body = new byte[bodyLength];
        System.arraycopy(data, MAGIC.length + 2, body, 0, bodyLength);

        return new CDTunnelPacket(body);
    }

    public byte[] getBody() {
        return body;
    }

    public void setBody(byte[] body) {
        this.body = body;
    }

    public int getBodyLength() {
        return body != null ? body.length : 0;
    }


    // Function to create body from JSON string
    public void setBodyFromJson(String jsonString) {
        this.body = jsonString.getBytes(StandardCharsets.UTF_8);
    }

    // Function to create body from Map
    public void setBodyFromMap(Map<String, Object> map) {
        Gson gson = new Gson();
        this.body = gson.toJson(map).getBytes(StandardCharsets.UTF_8);
    }

    public byte[] getBytes() {
        if (body == null || body.length > 65535) {
            throw new IllegalArgumentException("CDTunnel handshake body must contain at most 65535 bytes");
        }
        byte[] packetBytes = new byte[MAGIC.length + 2 + body.length];
        System.arraycopy(MAGIC, 0, packetBytes, 0, MAGIC.length);
        ByteBuffer.wrap(packetBytes, MAGIC.length, 2).putShort((short) body.length);
        System.arraycopy(body, 0, packetBytes, MAGIC.length + 2, body.length);
        return packetBytes;
    }

    public CDTunnelPacketClientParameters getClientParameters() {
        return this.clientParameters;
    }

    public String getServerAddress() {
        return serverAddress;
    }

    public int getServerRSDPort() {
        return serverRSDPort;
    }

    public Map<String, Object> getBodyMap() {
        String str = new String(body, StandardCharsets.UTF_8); // Convert byte array to string
        Gson gson = new Gson();
        Type typeToken = new TypeToken<Map<String, Object>>(){}.getType();
        return gson.fromJson(str, typeToken);
    }

    // fill the data
    public void updateForResponse() {
        if (this.body == null) {
            return;
        }

        Map<String,Object> map = getBodyMap();
        String expectedType = map.get("type").toString();
        if (expectedType.equalsIgnoreCase("serverHandshakeResponse")) {
            this.type = expectedType;
            this.serverAddress = map.get("serverAddress").toString();
            this.serverRSDPort = ((Double)map.get("serverRSDPort")).intValue();
            clientParameters = CDTunnelPacketClientParameters.createFromMap((Map<String, Object>) map.get("clientParameters"));
        }
    }

    @Override
    public String toString() {
        return """
                CDTunnelPacket
                type = %s
                serverAddress = %s
                serverRSDPort = %d
                clientParameters = %s
                """.formatted(this.type,this,serverAddress,this.serverRSDPort,clientParameters);
    }
}
