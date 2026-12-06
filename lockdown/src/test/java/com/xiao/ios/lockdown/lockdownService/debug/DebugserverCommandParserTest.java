package com.xiao.ios.lockdown.lockdownService.debug;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

import static com.xiao.ios.lockdown.lockdownService.debug.DebugserverCommandParser.unformatCommand;

public class DebugserverCommandParserTest {

    private static final Logger logger = LoggerFactory.getLogger(DebugserverCommandParserTest.class);


    @Test
    public void testQ1() throws Exception {
        var r1 = "$QSetLogging:bitmask=LOG_ALL|LOG_RNB_REMOTE|LOG_RNB_PACKETS;#CE";
        var a = unformatCommand(r1);
        System.out.println(a);

    }

    @Test
    public void test_setq_launch() throws Exception {
        var set_workdir_result = "$QSetMaxPacketSize:31303234#63";
        var cmd = unformatCommand(set_workdir_result);
        logger.info("{}",cmd);
        Assert.assertEquals(cmd.command,"QSetMaxPacketSize");
        Assert.assertEquals(cmd.parameter,"1024");
    }

    @Test
    public void test_setDir() throws Exception {
        var set_workdir_result = "$QSetWorkingDir:2F707269766174652F7661722F6D6F62696C652F436F6E7461696E6572732F446174612F4170706C69636174696F6E2F32434134353636412D313345452D343339442D423335432D353935383734353546453939#65";
        var cmd = unformatCommand(set_workdir_result);
        logger.info("{}",cmd);
        Assert.assertEquals(cmd.command,"QSetWorkingDir");
        Assert.assertEquals(cmd.parameter,"/private/var/mobile/Containers/Data/Application/2CA4566A-13EE-439D-B35C-59587455FE99");
    }

    @Test
    public void testA() throws Exception {
        var A1 = "$A194,0,2F707269766174652F7661722F636F6E7461696E6572732F42756E646C652F4170706C69636174696F6E2F39304542413342352D454132432D344438432D384535412D3532364135313846453845312F52756E6E65722E6170702F52756E6E6572#AC";
        var A2 = "$A180,0,2f707269766174652f7661722f636f6e7461696e6572732f42756e646c652f4170706c69636174696f6e2f30463133423035352d304334452d343637362d423938412d3639324445454543334135412f52756e6e65722e617070#4d";

        var cmd = unformatCommand(A2);
        System.out.println(cmd);


    }

    @Test
    public void testV_run() throws Exception {
        var cmd = "$vRun;2f707269766174652f7661722f636f6e7461696e6572732f42756e646c652f4170706c69636174696f6e2f30463133423035352d304334452d343637362d423938412d3639324445454543334135412f52756e6e65722e617070#d1";
        var p1 = "2f707269766174652f7661722f636f6e7461696e6572732f42756e646c652f4170706c69636174696f6e2f30463133423035352d304334452d343637362d423938412d3639324445454543334135412f52756e6e65722e617070";

        var out = unformatCommand(cmd);
        System.out.println(out);

        var p2 = DebugserverCommandParser.hexToAscii(p1);
        System.out.println(p2);
    }

}
