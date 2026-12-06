package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class CoreProfileSessionTapChannel extends Channel {

    public CoreProfileSessionTapChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    private static final Logger logger = LoggerFactory.getLogger(CoreProfileSessionTapChannel.class);

    private boolean isRunning = false;


    @Override
    public String getServiceName() {
        return Instruments.SERVICE.CORE_PROFILE_SESSION_TAP;
    }


    public void setConfig(String bundleId) throws IOException, InstrumentsException {

        List arguments = new ArrayList();
        NSDictionary dictionary = new NSDictionary();
        int time = 100; // ms
        dictionary.put("rp",100);             // 输出频率 ms
        dictionary.put("bg",1);
        NSArray tc = new NSArray(1);
        NSDictionary tc1 = new NSDictionary();
        tc1.put("kdf2", Arrays.asList(735576064, 19202048, 67895296, 835321856, 735838208, 554762240,
                730267648, 520552448, 117440512, 19922944, 17563648, 17104896, 17367040,
                771686400, 520617984, 20971520, 520421376));
        tc1.put("csd",128);
        tc1.put("tk",3);

        int[][] ta = {{3}, {0}, {2}, {1, 1, 0}};
        tc1.put("ta",ta);
        tc1.put("uuid", UUID.randomUUID().toString().toUpperCase());

        tc.setValue(0, tc1);

        NSDictionary tc2 = new NSDictionary();
        int [] tsf = {65537};
        int[][] ta2 = {{0}, {2}, {1, 1, 0}};

        tc2.put("tsf",tsf);
        tc2.put("ta",tc2);
        tc2.put("si",5000000);
        tc2.put("tk",1);
        tc2.put("uuid",UUID.randomUUID().toString().toUpperCase());

        arguments.add(tc1);
        arguments.add(tc2);

        arguments.add(dictionary);
        DTXMessage message = getDTXStream().invokeMethod("setConfig:", arguments, getChannelCode());
        logger.info("CoreProfileSessionTapChannel  setConfig message = {}",message.toString());


    }

    public void start() throws IOException, InstrumentsException {
        logger.info("start to read CoreProfileSessionTapChannel");
        if (isRunning == false) {
            DTXMessage message = getDTXStream().invokeMethod("start", null, getChannelCode());
            logger.info("start CoreProfileSessionTapChannel result = {}",message.toString());

            isRunning = true;
        }
    }

    public void stop() throws IOException, InstrumentsException {
        logger.info("stop CoreProfileSessionTapChannel");
        DTXMessage message = getDTXStream().invokeMethod("stop", null, getChannelCode());
        logger.info(message.toString());
    }


}
