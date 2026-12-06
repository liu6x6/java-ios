package com.xiao.ios.lockdown.lockdownService.instrument.channel;

import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.instrument.DTXMessageStream;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsException;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;

public class DeviceInfoChannel extends Channel {
    private static final Logger logger = LoggerFactory.getLogger(DeviceInfoChannel.class);
    public DeviceInfoChannel(DTXMessageStream DTXStream, int channelCode) {
        super(DTXStream, channelCode);
    }

    public String getServiceName() {
        return Instruments.SERVICE.DEVICE_INFO;
    }

    public NSArray getRunningProcesses() throws InstrumentsException, IOException {
        DTXMessage message = getDTXStream().invokeMethod("runningProcesses", null, getChannelCode());

        return (NSArray) message.payloadObject;
    }

    public List<String> listDirectory(String path) throws InstrumentsException, IOException {
        List arguments = new ArrayList();
        arguments.add(path);
        DTXMessage message = getDTXStream().invokeMethod("directoryListingForPath:", arguments, getChannelCode());
        var result = (NSArray) message.payloadObject;
        var files = new LinkedList<String>();
        for (NSObject object : result.getArray()) {
            files.add(object.toString());
        }
        return files;
    }

    public String execnameForPid(int Pid) throws InstrumentsException, IOException {
        List arguments = new ArrayList();
        arguments.add(Pid);
        DTXMessage message = getDTXStream().invokeMethod("execnameForPid:", arguments, getChannelCode());

        return ((NSString) message.payloadObject).getContent();
    }

    public String isRunningPid(int Pid) throws InstrumentsException, IOException {
        List arguments = new ArrayList();
        arguments.add(Pid);
        DTXMessage message = getDTXStream().invokeMethod("isRunningPid:", arguments, getChannelCode());

        return ((NSString) message.payloadObject).getContent();
    }

    public NSArray machTimeInfo() throws IOException, InstrumentsException {

        DTXMessage message = getDTXStream().invokeMethod("machTimeInfo", null, getChannelCode());
        NSArray resp = (NSArray) message.payloadObject;

        int mach_absolute_time = ((NSNumber) resp.objectAtIndex(0)).intValue();
        int numer = ((NSNumber) resp.objectAtIndex(1)).intValue();
        int denom = ((NSNumber) resp.objectAtIndex(2)).intValue();

        return resp;
    }

    public NSArray machKernelName() throws IOException, InstrumentsException {

        DTXMessage message = getDTXStream().invokeMethod("machKernelName", null, getChannelCode());
        NSArray resp = (NSArray) message.payloadObject;

        int mach_absolute_time = ((NSNumber) resp.objectAtIndex(0)).intValue();
        int numer = ((NSNumber) resp.objectAtIndex(1)).intValue();
        int denom = ((NSNumber) resp.objectAtIndex(2)).intValue();

        return resp;
    }

    /*
    <dict>
	<key>numberOfPhysicalCpus</key>
	<integer>6</integer>
	<key>hwCPUsubtype</key>
	<integer>2</integer>
	<key>numberOfCpus</key>
	<integer>6</integer>
	<key>hwCPUtype</key>
	<integer>16777228</integer>
	<key>hwCPU64BitCapable</key>
	<integer>1</integer>
</dict>
     */
    public NSDictionary hardwareInformation() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("hardwareInformation", null, getChannelCode());
        NSDictionary resp = (NSDictionary) message.payloadObject;

        logger.info("hardwareInformation = {}", resp.toXMLPropertyList());
        return resp;
    }

    // traceCodes 堆栈 code 码
    public String traceCodesFile() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("traceCodesFile", null, getChannelCode());
        logger.info(" traceCodesFile return message ={} ",message.toString());
        NSString result = (NSString) message.payloadObject;
        return result.getContent();
    }

    private Map<Long, String> parse(String parsed) {
        Map<Long, String> result = new HashMap<>();
        for (String line : parsed.split("\n")) {
            String[] parts = line.split("\t");
            long k = Long.parseLong(parts[0].replaceAll("^0x|^0X", ""), 16);
            String v = parts[1];
            result.put(k, v);
        }
        return result;
    }

    public Map traceCodesFileMap() throws IOException, InstrumentsException {
        String result = traceCodesFile();
        Map map = parse(result);
        return map;
    }

    // can not read
    public void sysmonProcessAttributes() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("sysmonProcessAttributes", null, getChannelCode());

//        DTXMessage message = getDTXStream().invokeMethod("sysmonProcessAttributes", null, getChannelCode(),true);
//        try {
//            NSObject plist = getDTXStream().readPlist();
//            logger.info("read LockdownloadMessage = {}",plist.toXMLPropertyList());
//        } catch (LockdownException e) {
//            logger.error(" could not read lockdown Message");
//        }
        logger.info("sysmonProcessAttributes message = {}", message.payloadObject);
    }

    // can not read
    public void sysmonSystemAttributes() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("sysmonSystemAttributes", null, getChannelCode());
        logger.info("sysmonSystemAttributes = {}", message.payloadObject);

    }

    // can not read
    public void sysmonCoalitionAttributes() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("sysmonCoalitionAttributes", null, getChannelCode());
        logger.info("sysmonCoalitionAttributes = {}", message.toString());

    }

    // can not read
    public void systemInformation() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("systemInformation", null, getChannelCode());
        logger.info("systemInformation = {}", message.payloadObject);

    }

    /*
 <plist version="1.0">
  <dict>
	<key>en2</key>
	<string>Ethernet Adapter (en2)</string>
	<key>en0</key>
	<string>Wi-Fi</string>
	<key>en1</key>
	<string>Ethernet Adapter (en1)</string>
	<key>lo0</key>
	<string>Loopback</string>
</dict>
</plist>
     */
    public void networkInformation() throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("networkInformation", null, getChannelCode());
        logger.info("networkInformation = {}", message.toString());

    }

    public void nameForUID(int uid) throws IOException, InstrumentsException {
        DTXMessage message = getDTXStream().invokeMethod("nameForUID", null, getChannelCode());
        logger.info("nameForUID = {}", message.toString());
    }

}
