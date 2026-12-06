package com.xiao.ios.lockdown.lockdownService.ostrace;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class Timestamp {
    // Define the formatter for "YYYY-MM-DD HH:MM:SS.mmmmmm"
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS");

    private long seconds;
    private long microseconds;

    public Timestamp(long seconds, long microseconds) {
        this.seconds = seconds;
        this.microseconds = microseconds;
    }

    public static Timestamp decode(byte[] data) {
        if (data == null || data.length != 12) {
            throw new IllegalArgumentException("Data must be exactly 12 bytes");
        }

        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        long seconds = Integer.toUnsignedLong(buffer.getInt(0));
        long microseconds = Integer.toUnsignedLong(buffer.getInt(8));
        return new Timestamp(seconds, microseconds);
    }

    public Instant toInstant() {
        long totalNanos = (seconds * 1_000_000_000L) + (microseconds * 1_000L);
        return Instant.ofEpochSecond(totalNanos / 1_000_000_000L, totalNanos % 1_000_000_000L);
    }

    // New method to format as "2025-03-20 14:33:34.323228"
    public String toFormattedString() {
        ZonedDateTime dateTime = ZonedDateTime.ofInstant(toInstant(), ZoneId.systemDefault());
        return FORMATTER.format(dateTime);
    }

    public static Timestamp fromString(String timestampStr) {
        String[] parts = timestampStr.split("\\.");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Timestamp string must be in format 'seconds.microseconds'");
        }
        long seconds = Long.parseLong(parts[0]);
        long microseconds = Long.parseLong(parts[1]);
        return new Timestamp(seconds, microseconds);
    }

    public byte[] encode() {
        ByteBuffer buffer = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(0, (int) seconds);
        buffer.putInt(4, 0);
        buffer.putInt(8, (int) microseconds);
        return buffer.array();
    }

    public long getSeconds() { return seconds; }
    public long getMicroseconds() { return microseconds; }

    @Override
    public String toString() {
        return "Timestamp{seconds=" + seconds + ", microseconds=" + microseconds + "}";
    }
}
