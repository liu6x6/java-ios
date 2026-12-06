package com.xiao.ios.lockdown.lockdownService.diagnostics;

import com.dd.plist.NSArray;
import com.dd.plist.NSDictionary;
import com.xiao.ios.lockdown.lockdownService.diagnostics.message.DiagnosticsRequest;
import com.xiao.ios.lockdown.lockdownService.diagnostics.message.DiagnosticsResponse;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class DiagnosticsLockdownClient extends BaseLockdownClient {
    private static final Logger logger = LoggerFactory.getLogger(DiagnosticsLockdownClient.class);

    private static final String[] MobileGestaltKeys = {"BasebandKeyHashInformation",
            "BasebandFirmwareManifestData",
            "DieId",
            "SerialNumber",
            "UniqueChipID",
            "WifiAddress",
            "CPUArchitecture",
            "BluetoothAddress",
            "EthernetMacAddress",
            "FirmwareVersion",
            "MLBSerialNumber",
            "ModelNumber",
            "RegionInfo",
            "RegionCode",
            "DeviceClass",
            "ProductType",
            "DeviceName",
            "UserAssignedDeviceName",
            "HWModelStr",
            "SigningFuse",
            "SoftwareBehavior",
            "SupportedKeyboards",
            "BuildVersion",
            "ProductVersion",
            "ReleaseType",
            "InternalBuild",
            "CarrierInstallCapability",
            "IsUIBuild",
            "InternationalMobileEquipmentIdentity",
            "MobileEquipmentIdentifier",
            "DeviceColor",
            "HasBaseband",
            "SupportedDeviceFamilies",
            "SoftwareBundleVersion",
            "SDIOManufacturerTuple",
            "SDIOProductInfo",
            "UniqueDeviceID",
            "InverseDeviceID",
            "ChipID",
            "PartitionType",
            "ProximitySensorCalibration",
            "CompassCalibration",
            "WirelessBoardSnum",
            "BasebandBoardSnum",
            "HardwarePlatform",
            "RequiredBatteryLevelForSoftwareUpdate",
            "IsThereEnoughBatteryLevelForSoftwareUpdate",
            "BasebandRegionSKU",
            "encrypted-data-partition",
            "SysCfg",
            "DiagData",
            "SIMTrayStatus",
            "CarrierBundleInfoArray",
            "AllDeviceCapabilities",
            "wi-fi",
            "SBAllowSensitiveUI",
            "green-tea",
            "not-green-tea",
            "AllowYouTube",
            "AllowYouTubePlugin",
            "SBCanForceDebuggingInfo",
            "AppleInternalInstallCapability",
            "HasAllFeaturesCapability",
            "ScreenDimensions",
            "IsSimulator",
            "BasebandSerialNumber",
            "BasebandChipId",
            "BasebandCertId",
            "BasebandSkeyId",
            "BasebandFirmwareVersion",
            "cellular-data",
            "contains-cellular-radio",
            "RegionalBehaviorGoogleMail",
            "RegionalBehaviorVolumeLimit",
            "RegionalBehaviorShutterClick",
            "RegionalBehaviorNTSC",
            "RegionalBehaviorNoWiFi",
            "RegionalBehaviorChinaBrick",
            "RegionalBehaviorNoVOIP",
            "RegionalBehaviorAll",
            "ApNonce"};

    private static final String SERVICE_NAME = "com.apple.mobile.diagnostics_relay";
    private static final String REQUEST = "Request";
    private static final String STATUS = "Status";
    private static final String SUCCESS = "Success";
    public static final String SCREEN_DIMENSIONS_KEY = "screen-dimensions";

    private DiagnosticsLockdownClient(LockdownClient lockdownClient) {
        super(lockdownClient);
    }

    public static DiagnosticsLockdownClient create(MuxdDeviceInfos device, MuxdClient muxdClient) throws DeviceScreenLockException {
        LockdownClient client = LockdownClient.connectService(device, SERVICE_NAME,muxdClient);
        return new DiagnosticsLockdownClient(client);
    }

    public void restart() {
        DiagnosticsRequest request = new DiagnosticsRequest();
        request.requestTpe = "Restart";
        try {
            executeRequest(request);
        } catch (Exception e) {
            logger.info("failed to restart device");
        }

    }

    public void shutdown() {
        DiagnosticsRequest request = new DiagnosticsRequest();
        request.requestTpe = "Restart";
        try {
            executeRequest(request);
        } catch (Exception e) {
            logger.info("failed to shutdown device");
        }
    }

    public void sleep() {
        DiagnosticsRequest request = new DiagnosticsRequest();
        request.requestTpe = "Sleep";
        try {
            executeRequest(request);

        } catch (Exception e) {
            logger.info("failed to restart device");
        }
    }

    public void goodbye() {
        DiagnosticsRequest request = new DiagnosticsRequest();
        request.requestTpe = "Goodbye";
        try {
            executeRequest(request);

        } catch (Exception e) {
            logger.info("failed to send goodbye device");
        }
    }

    public NSDictionary mobilegestalt(String[] keys) {
        NSDictionary request = new NSDictionary();
        if (null == keys) {
            keys = MobileGestaltKeys;
        }
        request.put("MobileGestaltKeys", keys);
        request.put(REQUEST,"MobileGestalt");
        try {
            getLockdownStream().writeLockdownMessage(request);
            NSDictionary response = getLockdownStream().readLockdownResponse();
            String status = (String) response.objectForKey(STATUS).toJavaObject();
            if (status.equalsIgnoreCase(SUCCESS)) {
                NSDictionary diagnostics =  (NSDictionary) response.objectForKey("Diagnostics");
                status = (String) response.objectForKey(STATUS).toJavaObject();
                if (status.equalsIgnoreCase(SUCCESS)) {
                    NSDictionary mobileGestaltDictionary = (NSDictionary) diagnostics.objectForKey("MobileGestalt");
                    status = (String) mobileGestaltDictionary.objectForKey(STATUS).toJavaObject();
                    if (status.equalsIgnoreCase(SUCCESS)) {
                        return  mobileGestaltDictionary;
                    } else {
                        logger.error("Failed to get MobileGestalt");
                    }
                } else  {
                    logger.error("Error for read Diagnostics");
                }

            } else {
                logger.error("lockdown error");
            }
        } catch (Exception e) {
            logger.info("failed to send mobilegestalt to device");
        }
        return new NSDictionary();
    }

    public NSDictionary ioregentry(String key,String ioClass, String plane) {
        NSDictionary request = new NSDictionary();
        request.put(REQUEST,"IORegistry");

        if (null != plane) {
            request.put(REQUEST,"CurrentPlane");
        }
        if (null != key) {
            request.put("EntryName",key);
        }
        if (null != ioClass) {
            request.put("EntryClass",ioClass);
        }

        try {
            getLockdownStream().writeLockdownMessage(request);
            NSDictionary response = getLockdownStream().readLockdownResponse();
            String status = (String) response.objectForKey(STATUS).toJavaObject();
            if (status.equalsIgnoreCase(SUCCESS)) {
                NSDictionary diagnostics =  (NSDictionary) response.objectForKey("Diagnostics");
                status = (String) response.objectForKey(STATUS).toJavaObject();
                if (status.equalsIgnoreCase(SUCCESS)) {
                    return (NSDictionary) diagnostics.objectForKey("IORegistry");
                } else  {
                    logger.error("Error for read Diagnostics");
                }
            } else {
                logger.error("lockdown error");
            }

        } catch (Exception e) {
            logger.info("Failed to send IORegistry to device");
        }
        return new NSDictionary();
    }

    //All, WiFi, GasGauge, NAND HDMI
    public void diagnostics(String type) {
        DiagnosticsRequest request = new DiagnosticsRequest();
        if (type != null) {
            request.requestTpe = type;
        } else {
            request.requestTpe = "All";
        }
        try {
            getLockdownStream().writeLockdownMessage(request.getNSDictionary());
            NSDictionary response = getLockdownStream().readLockdownResponse();
            logger.info("get response {}", response);

        } catch (Exception e) {
            logger.info("failed to send goodbye device");
        }
    }

    public NSDictionary queryIoRegistryEntry(String entryName, String entryClass) {
        DiagnosticsRequest request = new DiagnosticsRequest();
        request.entryClass = entryClass == null? entryClass: "";
        request.entryName = entryName == null? entryClass: "";

        return new NSDictionary();
    }


    private void executeRequest(DiagnosticsRequest request) throws IOException, LockdownException, DeviceScreenLockException {
        this.getLockdownStream().writeLockdownMessage(request);
        DiagnosticsResponse response = getLockdownStream().readLockdownResponse(DiagnosticsResponse.class);
        if (!response.status.equalsIgnoreCase(SUCCESS)) {
            logger.info("DiagnosticsResponse is not good");
        } else  {
            logger.info("DiagnosticsResponse command executed successfully.");
        }
    }
}
