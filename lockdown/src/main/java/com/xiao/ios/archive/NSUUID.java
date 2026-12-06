package com.xiao.ios.archive;

import com.dd.plist.*;
import com.dd.plist.NSObject;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.UUID;

public class NSUUID extends NSDictionary implements IClassInfo, IDirectSerialization, IUnarchivable {

    private UUID uuid;
    private byte[] uuidBytes;

    static {
        NSKeyedUnarchiver.registerClass(NSUUID.class);
    }

    public NSUUID() {
    }

    public void setUuid(byte[] uuidBytes) {
        this.uuidBytes = uuidBytes;
    }

    public byte[] getUuidBytes() {
        return this.uuidBytes;
    }

    public static NSUUID createFrmByte(byte[] data) {
        var d = NSUUID.getUUIDFromBytes(data);
        return new NSUUID(d);
    }
    public NSUUID(UUID uuid) {
        this.uuid = uuid;
        uuidBytes = getBytesFromUUID(uuid);
        put("NS.uuidbytes", uuidBytes);
    }

    public static byte[] getBytesFromUUID(UUID uuid) {
        ByteBuffer bb = ByteBuffer.wrap(new byte[16]);
        bb.putLong(uuid.getMostSignificantBits());
        bb.putLong(uuid.getLeastSignificantBits());

        return bb.array();
    }

    public static UUID getUUIDFromBytes(byte[] bytes) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(bytes);
        Long high = byteBuffer.getLong();
        Long low = byteBuffer.getLong();

        return new UUID(high, low);
    }

    @Override
    public String[] getClassNames() {
        return new String[]{"NSUUID", "NSObject"};
    }

    public NSObject unarchive(NSArray objects, Map<String, Object> info, NSKeyedUnarchiver unarchiver) {

        var uuidBytes = ((NSData)info.get("NS.uuidbytes")).bytes();
        var uuid = NSUUID.createFrmByte(uuidBytes);
        return uuid;
    }


    @Override
    public String toString() {
        return " UUID: " + this.uuid.toString();
    }
}

