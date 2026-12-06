package com.xiao.idb;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSObject;
import com.xiao.ios.IosDeviceManager;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.tools.Idevicediagnostics;
import com.xiao.ios.util.PlistUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

import java.io.IOException;
import java.util.Map;


@CommandLine.Command(name = "diagnostics",
        description = """
                Use diagnostics interface of a device running iOS 4 or later.
                                    
                     Where COMMAND is one of:
                        diagnostics [TYPE]         print diagnostics information from device by TYPE (All, WiFi, GasGauge, NAND)
                        mobilegestalt KEY [...]    print mobilegestalt keys passed as arguments separated by a space.
                        ioreg [PLANE]              print IORegistry of device, optionally by PLANE (IODeviceTree, IOPower, IOService) (iOS 5+ only)
                        ioregentry [KEY]           print IORegistry entry of device (AppleARMPMUCharger, ASPStorage, ...) (iOS 5+ only)
                        shutdown                   shutdown device
                        restart                    restart device
                        sleep                      put device into sleep mode (disconnects from host)
                """
)
public class DiagnosticsCommand implements Runnable {
    private static Logger logger = LoggerFactory.getLogger(DiagnosticsCommand.class);

    @CommandLine.Option(
            names = {"-u", "--uuid"},
            description = "Device uuid.",
            required = true)
    private String deviceId;

    @CommandLine.Option(
            names = {"shutdown"},
            description = "shutdown device")
    private boolean shutdown;


    @CommandLine.Option(
            names = {"restart"},
            description = "restart device")
    private boolean restart;

    @CommandLine.Option(
            names = {"sleep"},
            description = "put device into sleep mode (disconnects from host)")
    private boolean sleep;

    @CommandLine.Option(
            names = {"diagnostics"},
            description = "print diagnostics information from device by TYPE (All, WiFi, GasGauge, NAND)"
    )
    private String diagnosticsType;

    @CommandLine.Option(
            names = {"mobilegestalt"},
            description = "print mobilegestalt keys passed as arguments separated by a space"
    )
    private String mobilegestaltKey;


    @Override
    public void run() {
        // check the deviceId first
        if (shutdown) {
            try {
                IosDeviceManager.shareInstance().shutdownDevice(deviceId);
            } catch (DeviceScreenLockException e) {
                throw new RuntimeException(e);
            }

        } else if (restart) {
            try {
                IosDeviceManager.shareInstance().restartDevice(deviceId);
            } catch (DeviceScreenLockException e) {
                throw new RuntimeException(e);
            }

        } else if (sleep) {
            try {
                IosDeviceManager.shareInstance().sleepDevice(deviceId);
            } catch (DeviceScreenLockException e) {
                throw new RuntimeException(e);
            }

        }
        else if (diagnosticsType != null) {
//          current only support few
            try (Idevicediagnostics idevicediagnostics = new Idevicediagnostics(deviceId)) {
                idevicediagnostics.init();
              NSDictionary allInfo = idevicediagnostics.allInfo();
              for (Map.Entry<String, NSObject> entry : allInfo.entrySet()) {
                  System.out.println(entry.getKey() + " : " + PlistUtils.toDisplayString(entry.getValue()));
              }

            } catch (IOException | DeviceScreenLockException e) {
                logger.error("{} [iOS] Sleep device failed!", deviceId,e);
            }

        }
        else if (mobilegestaltKey != null) {

        }

    }
}