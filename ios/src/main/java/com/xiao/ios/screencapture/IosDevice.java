package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.usb.LibUSBUtil;
import org.javatuples.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.usb4java.*;

import javax.usb.*;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;
import java.util.Map;

public class IosDevice {

    public String serialNumber;
    private String productName;
    private String usbInfo;
    private int usbMuxConfigIndex;
    public int qtConfigIndex;

    private short vid;
    private short pid;

    private static final char[] sixteenTimesZero = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};

    static Logger logger = LoggerFactory.getLogger(IosDevice.class);

    // for test only
    public IosDevice(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public IosDevice(Device device) throws UnsupportedEncodingException, UsbException {
//        this.device = device;
        serialNumber = "";// TBD device.getSerialNumberString().trim();// will drop all zero at the end
        productName = "";// TBD device.getProductString();

        Pair<Integer, Integer> pair = LibUSBUtil.findConfigurations(device);
        this.usbMuxConfigIndex = pair.getValue0();
        this.qtConfigIndex = pair.getValue1();

//        UsbDeviceDescriptor usbDeviceDescriptor = device.getUsbDeviceDescriptor();
//        vid = usbDeviceDescriptor.idVendor();
//        pid = usbDeviceDescriptor.idProduct();
        this.usbInfo = device.toString();
    }

    public IosDevice(String serialNumber, String productName, int usbMuxConfigIndex, int qtConfigIndex, short vid, short pid, String usbInfo) {
        this.serialNumber = serialNumber;
        this.productName = productName;
        this.usbMuxConfigIndex = usbMuxConfigIndex;
        this.qtConfigIndex = qtConfigIndex;
        this.vid = vid;
        this.pid = pid;
        this.usbInfo = usbInfo;

    }

    public boolean isActivated() {
        return this.qtConfigIndex != -1;
    }

    // ActiveConfigNum returns the config id of the active configuration.
// The value corresponds to the ConfigInfo.Config field of one of the
// ConfigInfos of this Device.
    public int activeConfigNum(Device device) {
        DeviceHandle handle = new DeviceHandle();
        int result = LibUsb.open(device, handle);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to open USB device", result);
        }
        int configNum =   LibUSBUtil.activeConfigNum(handle);
        LibUsb.close(handle);
        return configNum;
    }

    // EnableQTConfig enables the hidden QuickTime Device configuration that will expose two new bulk endpoints.
// We will send a control transfer to the device via USB which will cause the device to disconnect and then
// re-connect with a new device configuration. Usually the usbmuxd will automatically enable that new config
// as it will detect it as the device's preferredConfig.
    public void enableQTConfig() throws InterruptedException { // return self?
        LibUSBUtil.enableQTConfig(this);
    }


    //ReOpen creates a new Ios device, opening it using VID and PID, using the given context
    public IosDevice reOpen(Context context) {
        Device device = LibUSBUtil.openDevice(this,context);
        return LibUSBUtil.mapToIosDevice(device);
    }

    public Device openDevice(Context context) {
        return LibUSBUtil.openDevice(this,context);
    }

    public void disableQTConfig() {
        LibUSBUtil.disableQTConfig(this);
    }

    public Map<String, String> detailsMap() {
        HashMap<String, String> map = new HashMap<>();
        map.put("deviceName", productName);
        map.put("usb_device_info", usbInfo);
        map.put("udid",  IosDevice.correct24CharacterSerial(serialNumber));
        map.put("screen_mirroring_enabled", "" + isActivated());
        return map;
    }

    // in usb the serialNumber has no dash
    // we need add it here
    public static String correct24CharacterSerial(String serialNumber) {
        String deviceUDID = serialNumber.trim();
        if (deviceUDID.length() == 24) {
            return String.format("%s-%s", deviceUDID.substring(0, 8), deviceUDID.substring(8));
        }
        return deviceUDID;
    }

    /*
     * ValidateUdid checks if a given udid is 25 or 40 characters long.
     * 25 character udids must be of format xxxxxxxx-xxxxxxxxxxxxxxxx.
     * Serialnumbers on the usb host contain no dashes. As a convenience ValidateUdid
     * returns the udid with the dash removed so it can be used
     * as a correct USB SerialNumber.
     */
    public static String validateUdid(String udid) throws QuickTimeException {
        int length = udid.length();
        if (length != 25 && length != 40) {
            logger.error("iOS device udid should be 40 or 25, udid = {}", udid);
            throw new QuickTimeException("iOS device udid should be 40 or 25, udid = " + udid);
        }
        if (length == 25) {
            if (udid.indexOf("-") != 8) {
                logger.error("Bad udud: {}, 25 char UDIDs must contain a dash at position 8", udid);
                throw new QuickTimeException("Bad udud: " + udid + " 25 char UDIDs must contain a dash at position 8");
            }
            String removedDash = udid.replace("-", "");
            return removedDash + new String(sixteenTimesZero);  // need add sixteenTimesZero
        }
        return udid;
    }



    // video only first
    public void startWithConsumer() throws InterruptedException {
        this.enableQTConfig();
    }

    //PrintDeviceDetails returns a list of device details ready to be JSON converted.
    public static Map<Integer,Map<String,String>> printDeviceDetails(IosDevice[] devices)  {
        Map<Integer,Map<String,String>> result = new HashMap<>();

         for (int i = 0; i< devices.length; i++) {
             result.put(i,devices[i].detailsMap());
         }
        return result;
    }

    @Override
    public String toString() {
        return  "IOSUSBDevice {" + '\n' +
                " SerialNumber = '" + serialNumber   + "'\n" +
                " ProductName = '" + productName     + "'\n" +
                " usbInfo = '" + usbInfo             + "'\n" +
                " usbMuxConfigIndex = " + usbMuxConfigIndex + '\n' +
                " qtConfigIndex = " + qtConfigIndex + '\n' +
                " vid = " + vid + '\n' +
                " pid = " + pid +  '\n' +
                '}';
    }
}
