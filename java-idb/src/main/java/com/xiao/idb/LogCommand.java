package com.xiao.idb;

import com.xiao.idb.utils.XPCHelper;
import com.xiao.ios.remote.RsdDevice;
import com.xiao.ios.tools.IdeviceSyslog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;


@CommandLine.Command(name = "log", description = "old ios sys log")
public class LogCommand extends BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(LogCommand.class);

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
        try(IdeviceSyslog syslog = new IdeviceSyslog(deviceId);) {
            syslog.start(System.out);
        } catch (Exception e) {
            logger.error("Could not start get device log");
        }

    }

    private void startRSD()  {
        RsdDevice rsdDevice = XPCHelper.prepareXPC(deviceId);
        try(IdeviceSyslog syslog = new IdeviceSyslog(rsdDevice)) {
            syslog.start(System.out);
        } catch (Exception e) {
            logger.error("Could not start get device log");
        }

    }

}
