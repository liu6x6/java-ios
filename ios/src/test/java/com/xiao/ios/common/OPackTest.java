package com.xiao.ios.common;

import org.testng.annotations.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.testng.Assert.*;

public class OPackTest {

    @Test(expectedExceptions = IllegalArgumentException.class)
    public void testEncode() throws IOException {

        Map<String, Object> testObject = new HashMap<>();
        testObject.put("string", "new string");
        testObject.put("data_0", new byte[0]);
        testObject.put("data_20", new byte[20]);
        testObject.put("data_0xFF", new byte[0xFF]);
        testObject.put("data_too_long", new byte[0xFFF]);
        byte[] result = OPack.encode(testObject);
        assertTrue(result.length != 0);
    }
}