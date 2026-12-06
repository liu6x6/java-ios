package com.xiao.ios.tools;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.lockdownService.instrument.Instruments;
import com.xiao.ios.lockdown.lockdownService.instrument.InstrumentsServer;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import java.util.function.Consumer;


public class AUTMetrics extends BaseDeviceTool {

    private static final Logger logger = LoggerFactory.getLogger(AUTMetrics.class);

    public static class AUTMetricsData {
        private final int cpuCount;  //cpu count of iDevice
        private final long totalMemory; //iDevice total memory in KB
        private final int pid; //target Process pid
        private final String name; //target Process name
        private final double cpu; //the cpu target process consumes
        private final long mem;  //the memory target process consumes
        private final long freeMem; // freeMemory
        private final long takenMem;

        public int getCpuCount() {
            return cpuCount;
        }

        public long getTotalMemory() {
            return totalMemory;
        }

        public int getPid() {
            return pid;
        }

        public String getName() {
            return name;
        }

        public double getCpu() {
            return cpu;
        }

        public long getMem() {
            return mem;
        }

        public long getFreeMem() {
            return freeMem;
        }

        public long getTakenMem() {
            return takenMem;
        }

        public AUTMetricsData(int cpuCount, long totalMemory, int pid, String name, double cpu, long mem, long takenMem) {
            this.cpuCount = cpuCount;
            this.totalMemory = totalMemory;
            this.pid = pid;
            this.name = name;
            this.cpu = cpu;
            this.mem = mem;
            this.freeMem = totalMemory - takenMem;
            this.takenMem = takenMem;
        }

        @Override
        public String toString() {
            return "AUTMatrixsData {" +
                    "cpuCount=" + cpuCount +
                    ", totalMemory=" + totalMemory +
                    ", pid=" + pid +
                    ", name='" + name + '\'' +
                    ", cpu=" + cpu +
                    ", mem=" + mem +
                    ", freeMem=" + freeMem +
                    ", takenMem=" + takenMem +
                    '}';
        }
    }

    private InstrumentsServer instrumentsServer;

    public AUTMetrics(String deviceUdid) {
        super(deviceUdid);
        prepareDevice();
    }

    private void initInstrumentsServer() {
        try {
            RsdDevice rsdDevice = Entrance.getDeviceManager().get(deviceUDID);
            if (rsdDevice != null) {
                if (rsdDevice.trustedRsd == null) {
                    rsdDevice.connectTrustedRsd();
                }
                var host = rsdDevice.trustedRsd.address;
                var port = rsdDevice.trustedRsd.getServicePort(Instruments.RSD_SERVICE_NAME);
                instrumentsServer = InstrumentsServer.create(device, host, port);
            } else {
                instrumentsServer = InstrumentsServer.create(device);
            }
        } catch (RemoteServiceConnectionException e) {
            logger.error("RemoteServiceConnectionException caught!", e);
            Entrance.removeDevice(device.getUDID());
        } catch (Exception e) {
            logger.error("Could not start InstrumentsServer", e);
        }
    }

    private List<Object> generateArguments() {
        List<String> procAttrs = Arrays.asList("pid", "name", "cpuUsage", "physFootprint");
        List<Object> arguments = new ArrayList<>();
        NSDictionary dictionary = new NSDictionary();
        int time = 1000; // ms
        dictionary.put("ur",time);
        dictionary.put("bm",0);
        dictionary.put("procAttrs",procAttrs);
        dictionary.put("sysAttrs", List.of("physMemSize"));
        dictionary.put("cpuUsage",true);
        dictionary.put("sampleInterval",time * 1000000);
        arguments.add(dictionary);
        return arguments;
    }

    private Consumer<DTXMessage> generateProcessInfoCallback(String processName, Consumer<AUTMetricsData> callback) {
        return dtx -> {
            if (dtx.payloadObject instanceof NSArray array) {
                int cpuCount = 1;
                long totalMemory = 0;
                long takenMemory = 0;
                int pid = 0;
                double pcpu = 0;
                String pName = "";
                long pMem = 0;
                for (int i = 0; i < array.count(); i++) {
                    NSDictionary dict = (NSDictionary) array.objectAtIndex(i);
                    if (dict.containsKey("CPUCount")) {
                        cpuCount = ((NSNumber) dict.get("CPUCount")).intValue();
                    }
                    if (dict.containsKey("System")) {
                        totalMemory = ((NSNumber) ((NSArray) dict.get("System")).objectAtIndex(0)).longValue() * 16;
                    }
                    if (dict.containsKey("Processes")) {
                        NSDictionary processes = (NSDictionary) dict.get("Processes");
                        for (String allPid : processes.allKeys()) {
                            NSArray process = (NSArray) processes.objectForKey(allPid);
                            NSString name = (NSString) process.objectAtIndex(1);
                            long mem = 0;
                            if (process.objectAtIndex(3) != null) {
                                mem = ((NSNumber) process.objectAtIndex(3)).longValue() / 1024;
                                takenMemory += mem;
                            }
                            if (name.getContent().equals(processName)) {
                                pName = name.getContent();
                                pid = ((NSNumber) process.objectAtIndex(0)).intValue();
                                pMem = mem;
                                if (process.objectAtIndex(2) != null) {
                                    pcpu = ((NSNumber) process.objectAtIndex(2)).doubleValue();
                                    if (!instrumentsServer.isiOSGreaterThan14()) {
                                        pcpu = pcpu * 40;
                                    }
                                }
                            }
                        }
                    }
                }
                if (totalMemory > 0 && !pName.isEmpty()) {
                    AUTMetricsData data = new AUTMetricsData(cpuCount, totalMemory, pid, pName, pcpu, pMem, takenMemory);
                    callback.accept(data);
                }
            }
        };
    }

    public boolean getMetrics(String bundleId, Consumer<AUTMetricsData> callback) {
        initInstrumentsServer();
        String processName = getProcessName(bundleId);
        if (processName == null) {
            logger.error("get process name for {} failed", bundleId);
            return false;
        }
        List<Object> arguments = generateArguments();
        Consumer<DTXMessage> processInfoCallback = generateProcessInfoCallback(processName, callback);
        Consumer<Exception> abortCallback = exception -> callback.accept(null);
        try {
            instrumentsServer.registerAbortCallback(abortCallback);
            instrumentsServer.registerChannelCallback(Instruments.SERVICE.SYS_MON_TAP, processInfoCallback);
            instrumentsServer.call(Instruments.SERVICE.SYS_MON_TAP, "setConfig:", arguments, true);
            instrumentsServer.call(Instruments.SERVICE.SYS_MON_TAP, "start", null, true);
        } catch (IOException e) {
            logger.error("start getting metrics via instrumentServer failed: ", e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return true;
    }

    public void stopGetMetrics() {
        try {
            if(instrumentsServer != null) {
                instrumentsServer.call(Instruments.SERVICE.SYS_MON_TAP, "stop", null, true);
                instrumentsServer.stop();
            }
        } catch (IOException e) {
            logger.error("stop getting metrics failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String getProcessName(String bundleId) {
        //check to see if it's native app first
        if(bundleId.equals("com.apple.mobilesafari")) {
            return "MobileSafari";
        } else if (bundleId.equals("com.apple.Preferences")) {
            return "Preferences";
        } else if (bundleId.equals("com.apple.MobileSMS")) {
            return "MobileSMS";
        } else if (bundleId.equals("com.apple.mobilephone")) {
            return "MobilePhone";
        } else if (bundleId.equals("com.apple.mobilemail")) {
            return "MobileMail";
        } else if (bundleId.equals("com.apple.mobilecal")) {
            return "MobileCal";
        } else if (bundleId.equals("com.apple.camera")) {
            return "Camera";
        }
        try {
            List<Object> args = Arrays.asList(new NSDictionary(), new NSString(""));
            DTXMessage dtx = instrumentsServer.call(Instruments.SERVICE.APPLICATION_LISTING, "installedApplicationsMatching:registerUpdateToken:", args, true);
            if (dtx.payloadObject instanceof NSArray array) {
                for (int i = 0; i < array.count(); i++) {
                    NSDictionary dict = (NSDictionary) array.objectAtIndex(i);
                    String bId = ((NSString) dict.get("CFBundleIdentifier")).getContent();
                    if (bId.equals(bundleId)) {
                        return ((NSString) dict.get("ExecutableName")).getContent();
                    }
                }
            }
        } catch (IOException e) {
            logger.error("get process name failed: ", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }
}
