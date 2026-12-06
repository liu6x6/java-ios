package com.xiao.ios.lockdown.lockdownService.ostrace;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class SyslogEntry {

    public enum Level {
        Notice(0), Info(0x01), Debug(0x02), Error(0x10), Fault(0x11);

        private final byte value;

        Level(int value) {
            this.value = (byte) value;
        }

        public static Level fromByte(byte value) {
            switch (value){

                case 0x01:
                    return Level.Info;
                case 0x02:
                    return Level.Debug;
                case 0x10:
                    return Level.Error;
                case 0x11:
                    return Level.Fault;
                default:
                    return Level.Notice;

            }

        }
    }

    public int pid;
    public Timestamp timestamp;
    public Level level;
    public String filename;
    public String imageName;
    public String message;
    public String subsystem;
    public String category;

    public int activityId;
    public int threadId;


    public static SyslogEntry fromBytes(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        buffer.position(9); // Skip 9 bytes
        int pid = buffer.getInt();
        //13
        buffer.position(buffer.position() + 26); // Skip 42 bytes
        //37
        int activityId = buffer.getInt();
       // 43
        buffer.position(buffer.position() + 12); // Skip 42 bytes
//index = 55
        int seconds = buffer.getInt();
        buffer.position(buffer.position() + 4); // Skip 4 bytes
        int microseconds = buffer.getInt();
        Timestamp timestamp = new Timestamp(seconds, microseconds);

        buffer.position(buffer.position() + 1); // Skip 1 byte

        Level level = Level.fromByte(buffer.get());
// 69

        buffer.position(buffer.position() + 14);
// 83
        int threadId = buffer.getInt();
        buffer.position(buffer.position() + 20); // Skip 38 bytes
// 107
        int imageNameSize = buffer.getShort() & 0xFFFF;
        int messageSize = buffer.getShort() & 0xFFFF;

        buffer.position(buffer.position() + 6); // Skip 6 bytes

        int subsystemSize = buffer.getInt();
        int categorySize = buffer.getInt();

        buffer.position(buffer.position() + 4); // Skip 4 bytes

        String filename = readNullTerminatedString(buffer);
        String imageName = readString(buffer, imageNameSize);
        String message = readString(buffer, messageSize);

        String subsystem = null, category = null;
        if (buffer.position() < data.length && (subsystemSize & 0xffff) > 0 ) {
            subsystem = readString(buffer, subsystemSize);
        }
        if (buffer.position() < data.length &&  (categorySize  & 0xffff) > 0) {
            category = readString(buffer, categorySize);
        }

        SyslogEntry syslogEntry =  new SyslogEntry(pid, timestamp, level, filename, imageName, message, subsystem, category);
        syslogEntry.threadId = threadId;
        syslogEntry.activityId = activityId;
        return  syslogEntry;
    }

    private static String readNullTerminatedString(ByteBuffer buffer) {
        StringBuilder sb = new StringBuilder();
        while (true) {
            byte b = buffer.get();
            if (b == 0) break;
            sb.append((char) b);
        }
        return sb.toString();
    }

    private static String readString(ByteBuffer buffer, int size) {
        byte[] bytes = new byte[size];
        buffer.get(bytes);
        return new String(bytes, StandardCharsets.UTF_8).trim();
    }

    public SyslogEntry(int pid, Timestamp timestamp, Level level, String filename, String imageName, String message, String subsystem, String category) {
        this.pid = pid;
        this.timestamp = timestamp;
        this.level = level;
        this.filename = filename;
        this.imageName = imageName;
        this.message = message;
        this.subsystem = subsystem;
        this.category = category;
    }

    public String toLog() {
        StringBuilder log = new StringBuilder();
        // Append timestamp with system default ZoneId
        log.append(timestamp.toFormattedString()).append(" ");

        // Use only the file name from the Path, not the full path
        String shortFileName = Path.of(filename).getFileName().toString();
        String shortImageName = Path.of(imageName).getFileName().toString();


        log.append(shortFileName).append("{").append(shortImageName).append("}[").append(pid).append("] ");

        log.append("<").append(level.toString()).append(">: ");

        // Append message
        log.append(message);

        return log.toString();
    }

    @Override
    public String toString() {
        return "SyslogEntry{" +
                "pid=" + pid +
                ", timestamp=" + timestamp +
                ", level=" + level +
                ", filename='" + filename + '\'' +
                ", imageName='" + imageName + '\'' +
                ", message='" + message + '\'' +
                ", subsystem='" + subsystem + '\'' +
                ", category='" + category + '\'' +
                '}';
    }


}
