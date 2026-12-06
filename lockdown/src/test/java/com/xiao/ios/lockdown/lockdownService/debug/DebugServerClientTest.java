package com.xiao.ios.lockdown.lockdownService.debug;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DebugServerClientTest {

    private static final Logger logger = LoggerFactory.getLogger(DebugServerClientTest.class);
    private static String prefix = "$";

//
//    @Test
//    public void test_formatCommand() {
//        String cmd1 = "QSetLogging:bitmask=LOG_ALL|LOG_RNB_REMOTE|LOG_RNB_PACKETS;";
//
//        DebugServerClient client = new DebugServerClient();
//        var comd1_out = client.formatCommand(prefix,cmd1,null,true);
//
//        logger.info(comd1_out);
//        Assert.assertEquals("$QSetLogging:bitmask=LOG_ALL|LOG_RNB_REMOTE|LOG_RNB_PACKETS;#CE",comd1_out);
//
//    }
//
//    @Test
//    public void test_formatCommand_setMaxSize() {
//        String cmd1 = "QSetMaxPacketSize:";
//        var argument = "1024";
//
//        DebugServerClient client = new DebugServerClient();
//        var comd1_out = client.formatCommand(prefix,cmd1,argument,true);
//
//        logger.info(comd1_out);
//        Assert.assertEquals("$QSetMaxPacketSize:31303234#63",comd1_out);
//
//    }
//
//    @Test
//    public void test_formatCommand_setworkingDir() {
//        String cmd1 = "QSetWorkingDir:";
//        var argument = "/private/var/mobile/Containers/Data/Application/2CA4566A-13EE-439D-B35C-59587455FE99";
//        var result = "$QSetWorkingDir:2F707269766174652F7661722F6D6F62696C652F436F6E7461696E6572732F446174612F4170706C69636174696F6E2F32434134353636412D313345452D343339442D423335432D353935383734353546453939#65";
//
//        DebugServerClient client = new DebugServerClient();
//        var comd1_out = client.formatCommand(prefix,cmd1,argument,true);
//
//        logger.info(comd1_out);
//        Assert.assertEquals(result,comd1_out);
//
//    }




}
