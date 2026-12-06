package com.xiao.idb;


import com.dd.plist.*;
import com.xiao.ios.lockdown.lockdownService.installation.AppInfo;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.tools.Ideviceinstaller;
import com.xiao.ios.tools.InstrumentsContainer;
import com.xiao.idb.utils.MyLogger;
import com.xiao.idb.utils.XPCHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


@CommandLine.Command(
        name = "ps",
        description = "Dumps a list of running processes on the ios device"
)
public class PSCommand extends BaseCommand {

    private static final Logger logger = LoggerFactory.getLogger(PSCommand.class);
    private InstrumentsContainer instrumentsContainer;

    @Override
    public void run() {
        super.run();

        getAllProcess();

        close();
    }

    private void close() {
        try {
            instrumentsContainer.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void getAllProcess()  {

        try {
            if (XPCHelper.isVersionGreatThan17(deviceId)) { // need use the xpc way to do it
                XPCHelper.prepareXPC(deviceId);
                instrumentsContainer = new InstrumentsContainer(deviceId,true);

            } else {
                instrumentsContainer = new InstrumentsContainer(deviceId);
            }
            getAllProcess1();

        } catch (RuntimeException e) {
            logger.error("Falied to getAllProcess from iOS devices",e);
        }

    }

    private void getAllProcess1()  {
        try {
            NSArray array =  instrumentsContainer.getAllProcess();
//            printArray(array);
            printDynamicTableLeftAligned(array);

        } catch (Exception e) {
            logger.error("could not get all process",e);
            MyLogger.logError("could not get all process");
        }
    }

    private void printArray(NSArray array) {
        MyLogger.logInfo("PID       name          startDate");
        for (Object info : array.getArray()) {
            NSDictionary processInfo = (NSDictionary) info;
            int pid = ((NSNumber) processInfo.get("pid")).intValue();
            String name = ((NSString) processInfo.get("name")).getContent();
            boolean isApplication = ((NSNumber) processInfo.get("isApplication")).boolValue();
            if (isApplication) {
                String startDate = processInfo.get("startDate") == null ? "" : processInfo.get("startDate").toString();
                MyLogger.logInfo( String.format("%-5d", pid) + "   " +  name + "   " + startDate );
            }
        }

    }

    public void printDynamicTableLeftAligned(NSArray dataList) {
        int pidWidth = 5;
        int nameWidth = 28;
        int dateWidth = 22;
        int bundleIdWidth = 40;

        for (Object row : dataList.getArray()) {
            NSDictionary map = (NSDictionary)row;

            boolean isApplication = ((NSNumber) map.get("isApplication")).boolValue();
            if (isApplication) {
                String startedTime = map.get("startDate") == null ? "" : map.get("startDate").toString();
                startedTime = formatDateString(startedTime);
                nameWidth = Math.max(nameWidth, startedTime.length());
                dateWidth = Math.max(dateWidth, (map.get("name")).toString().length());
            }
        }

        // Use negative widths for left alignment
        String headerFormat = "%-" + pidWidth + "s | %-" + nameWidth + "s | %-" + dateWidth + "s | %-" + bundleIdWidth + "s%n";
        String rowFormat = "%-" + pidWidth + "s | %-" + nameWidth + "s | %-" + dateWidth + "s | %-" + bundleIdWidth + "s%n";

        // Print header
        MyLogger.logInfoBoldWithoutNewLine(String.format(headerFormat , "pid" , "name" , "startDate","bundleId"));
        MyLogger.logInfo("-".repeat(pidWidth + nameWidth + dateWidth + bundleIdWidth + 4));

        Map<String,AppInfo> applist = getAPPlist();
        // Print each row
        for (Object row : dataList.getArray()) {
            NSDictionary processInfo = (NSDictionary) row;

            boolean isApplication = ((NSNumber) processInfo.get("isApplication")).boolValue();
            if (isApplication) {
                String realName = processInfo.get("realAppName").toString();
                Path path = Paths.get(realName).getParent();
//                logger.debug("\n {} \n {} \n",realName,path);
                var displayName = "";
                var key =  path.toString().trim();
                var appInfo = applist.get(key);
                if (appInfo != null) {
                    displayName = appInfo.bundleId;
                }

                String p = processInfo.get("pid").toString();
                String pid = String.valueOf(p).substring(0, Math.min(5, p.length()));
                String name = processInfo.get("name").toString().trim();
                String startedTime = processInfo.get("startDate") == null ? "" : processInfo.get("startDate").toString();
                startedTime = formatDateString(startedTime);
                MyLogger.logInfoWithoutNewLine(String.format(rowFormat, pid, name, startedTime, displayName));
            }
        }
    }

    private Map<String,AppInfo> getAPPlist() {
        Map<String,AppInfo> result = new HashMap<>();
        try (Ideviceinstaller ideviceinstaller = new Ideviceinstaller(deviceId)) {
            List<AppInfo> list = ideviceinstaller.listAllApps();
            for (AppInfo appInfo : list) {
//                logger.debug("\n {} \n {} \n",appInfo.path,appInfo.bundleId);
                var path = appInfo.path.trim();
                if (path.startsWith("/private")) {
                    path = path.substring(8);
                }
                result.put(path,appInfo);

            }

        } catch (DeviceScreenLockException | IOException | LockdownException e) {
            logger.error("failed to get app list from devices");
        }
         return result;
    }

    private static final DateTimeFormatter inputFormatter = new DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern("EEE MMM dd HH:mm:ss 'CST' yyyy")
            .toFormatter(Locale.US);

    public static String formatDateString(String input) {
        try {
            DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("yyyy-MMM-dd HH:mm:ss");
            LocalDateTime dateTime = LocalDateTime.parse(input, inputFormatter);
            return dateTime.format(outputFormatter);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format: " + input, e);
        }
    }
}
