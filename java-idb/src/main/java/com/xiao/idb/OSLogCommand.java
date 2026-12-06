package com.xiao.idb;


import com.xiao.idb.utils.XPCHelper;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.tools.OStraceLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

@CommandLine.Command(name = "oslog", description = "new ios os log")
public class OSLogCommand extends BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(OSLogCommand.class);

    @Override
    public void run() {
        super.run();
        if (useRSD) {
            startRSD();
        } else {
            start();
        }

    }

    private void start() {
        try(OStraceLog syslog = new OStraceLog(deviceId);) {
            syslog.start(System.out);
        } catch (Exception e) {
            logger.error("Could not start get device log");
        }

    }

    private void startRSD()  {
        RsdDevice rsdDevice = XPCHelper.prepareXPC(deviceId);
        try(OStraceLog syslog = new OStraceLog(rsdDevice)) {
            syslog.start(System.out);
        } catch (Exception e) {
            logger.error("Could not start get device log");
        }

    }

}
