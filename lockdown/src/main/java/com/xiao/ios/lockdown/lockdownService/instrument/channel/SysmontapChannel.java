package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSString;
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


public class SysmontapChannel extends Channel {

    private static final Logger logger = LoggerFactory.getLogger(SysmontapChannel.class);

    private boolean isRunning = false;

    public SysmontapChannel(DTXMessageStream dtxStream, int channelCode) {
        super(dtxStream, channelCode);
    }

    @Override
    public String getServiceName() {
        return Instruments.SERVICE.SYS_MON_TAP;
    }


    public void setConfig() throws IOException, InstrumentsException {
        logger.info("set config");
        List<String> procAttrs = Arrays.asList("pid", "name", "cpuUsage", "physFootprint","diskBytesWritten","threadCount");

        List arguments = new ArrayList();
        NSDictionary dictionary = new NSDictionary();
        int time = 1000; // ms
        dictionary.put("ur",time);                  // 输出频率 ms
        dictionary.put("bm",0);
        dictionary.put("procAttrs",procAttrs);
//        dictionary.put("sysAttrs",sysAttrs());      // 系统信息字段
        dictionary.put("cpuUsage",true);
        dictionary.put("sampleInterval",time * 1000000);
        arguments.add(dictionary);

        DTXMessage message = getDTXStream().invokeMethod("setConfig:", arguments, this.getChannelCode());
        logger.info("set config complete");
    }

    public void start() throws IOException, InstrumentsException {
        logger.info("start to read Sysmontap");
        if (isRunning == false) {

            DTXMessage message = getDTXStream().invokeMethod("start", null, this.getChannelCode());
            isRunning = true;
        }

    }

    public void stop() throws IOException, InstrumentsException {
        logger.info("stop Sysmontap");
        DTXMessage message = getDTXStream().invokeMethod("stop", null, this.getChannelCode());
    }


}
