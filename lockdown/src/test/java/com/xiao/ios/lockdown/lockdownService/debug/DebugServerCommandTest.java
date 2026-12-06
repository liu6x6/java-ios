package com.xiao.ios.lockdown.lockdownService.debug;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

public class DebugServerCommandTest {
    private static final Logger logger = LoggerFactory.getLogger(DebugServerClientTest.class);


    @Test
    public void test_formatCommand() {
        String name = "QSetLogging:bitmask=LOG_ALL|LOG_RNB_REMOTE|LOG_RNB_PACKETS;";

        DebugServerCommand client = new DebugServerCommand(name,null);
        var comd1_out = client.formatCommand(null,true);

        logger.info(comd1_out);
        Assert.assertEquals("$QSetLogging:bitmask=LOG_ALL|LOG_RNB_REMOTE|LOG_RNB_PACKETS;#CE",comd1_out);

    }

    @Test
    public void test_formatCommand_setMaxSize() {
        String cmd1 = "QSetMaxPacketSize:";
        var argument = "1024";
        var argv = List.of(
                argument
        );

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(argument,true);

        logger.info(comd1_out);
        Assert.assertEquals("$QSetMaxPacketSize:31303234#63",comd1_out);

    }

    @Test
    public void test_formatCommand_networkingDir() {
        String cmd1 = "QSetWorkingDir:";
        var argument = "/private/var/mobile/Containers/Data/Application/2CA4566A-13EE-439D-B35C-59587455FE99";
        var argv = List.of(
                argument
        );

        var result = "$QSetWorkingDir:2F707269766174652F7661722F6D6F62696C652F436F6E7461696E6572732F446174612F4170706C69636174696F6E2F32434134353636412D313345452D343339442D423335432D353935383734353546453939#65";

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(argument,true);

        logger.info(comd1_out);
        Assert.assertEquals(result,comd1_out);

    }

    @Test
    public void test_formatCommand_A() throws Exception {
        String cmd1 = "A";
        var argument = "/private/var/containers/Bundle/Application/90EBA3B5-EA2C-4D8C-8E5A-526A518FE8E1/Runner.app/Runner";
        var argv = List.of(
                argument
        );

        var result = "$A194,0,2F707269766174652F7661722F636F6E7461696E6572732F42756E646C652F4170706C69636174696F6E2F39304542413342352D454132432D344438432D384535412D3532364135313846453845312F52756E6E65722E6170702F52756E6E6572#AC";

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);

        var codedArgv = client.setArgv(argv);

//        var comd1_out = client.formatCommand(null,true);

        logger.info(codedArgv);
        Assert.assertEquals(result,codedArgv);

    }

    @Test
    public void test_formatCommand_qLaunchSuccess() {
        String cmd1 = "qLaunchSuccess";
        List<String> argv = List.of();

        var result = "$qLaunchSuccess#A5";
        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(true);

        logger.info(comd1_out);
        Assert.assertEquals(result,comd1_out);

    }

    @Test
    public void test_formatCommand_HC0() {
        String cmd1 = "Hc0";
        List<String> argv = List.of();

        var result = "$Hc0#DB";

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(true);

        logger.info(comd1_out);
        Assert.assertEquals(result,comd1_out);

    }

    @Test
    public void test_formatCommand_c() {
        String cmd1 = "c";
        List<String> argv = List.of();

        var result = "$c#63";

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(true);

        logger.info(comd1_out);
        Assert.assertEquals(result,comd1_out);

    }

    @Test
    public void test_formatCommand_k() {
        String cmd1 = "k";
        List<String> argv = List.of();

        var result = "$k#6B";

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(true);

        logger.info(comd1_out);
        Assert.assertEquals(result,comd1_out);

    }


    @Test
    public void test_formatCommand_03() {
//        24 03 23 30 33
        String cmd1 = "\u0003";
        List<String> argv = List.of();

        var result = new byte[] {0x24,0x03,0x23,0x30,0x33};

        DebugServerCommand client = new DebugServerCommand(cmd1,argv);
        var comd1_out = client.formatCommand(true);

        byte[] bytes = comd1_out.getBytes(StandardCharsets.UTF_8);
        logger.info(comd1_out);
        Assert.assertEquals(comd1_out.length(),5);
        Assert.assertEquals(bytes,result);
    }




}
