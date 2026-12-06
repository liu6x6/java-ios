package com.xiao.ios.lockdown.lockdownService.ostrace;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class TimestampTest {

    private final Logger logger = LoggerFactory.getLogger(TimestampTest.class);


    @Test
    public void test_from_byte() {
        byte[] data = new byte[]{0x56, (byte) 0xae, (byte) 0xdb, 0x67, 0x00, 0x00, 0x00, 0x00, (byte) 0x96, 0x39, 0x0c, 0x00};
        Timestamp timestamp = Timestamp.decode(data);

        var string = timestamp.toFormattedString();

        logger.info(string);
        Assert.assertEquals(string,"2025-03-20 13:57:42.801174");

    }
}
