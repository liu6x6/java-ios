package com.xiao.ios.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

public class IdeviceFetchsymbolsITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdeviceFetchsymbolsTest");

    @Test
    public void  test_tool() throws Exception {
        String udid = "00008101-0004084126D0001E";
        udid = "00008110-00160D460A32801E";
        udid = "00008110-001209113410401E";
        String folder = "/Users/xl/Desktop/111/16";
        IdeviceFetchsymbols ideviceFetchsymbols = new IdeviceFetchsymbols(udid, folder);
//        ideviceFetchsymbols.getFileList();
        ideviceFetchsymbols.fetchSymbols();

    }
}
