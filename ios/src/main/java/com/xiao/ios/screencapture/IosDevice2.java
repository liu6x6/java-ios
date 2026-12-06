package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.usb.USBUtil;
import org.javatuples.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.usb.*;
import java.io.UnsupportedEncodingException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// this class need only using the new javafx usb API
public class IosDevice2 {
    public String serialNumber;
    private String productName;
    private String usbInfo;
    private int usbMuxConfigIndex;
    public int qtConfigIndex;

    private short vid;
    private short pid;

    private static final char[] sixteenTimesZero = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};

    static Logger logger = LoggerFactory.getLogger(IosDevice2.class);

    // for test only
    public IosDevice2(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public IosDevice2(UsbDevice device) throws UnsupportedEncodingException, UsbException {
//        this.device = device;
        serialNumber = device.getSerialNumberString().trim();// will drop all zero at the end
        productName = device.getProductString();

        Pair<Integer, Integer> pair = USBUtil.findConfigurations(device);
        this.usbMuxConfigIndex = pair.getValue0();
        this.qtConfigIndex = pair.getValue1();
        UsbDeviceDescriptor usbDeviceDescriptor = device.getUsbDeviceDescriptor();
        vid = usbDeviceDescriptor.idVendor();
        pid = usbDeviceDescriptor.idProduct();
        this.usbInfo = device.toString();
    }

    public IosDevice2(String serialNumber, String productName, int usbMuxConfigIndex, int qtConfigIndex, short vid, short pid, String usbInfo) {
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
    public byte activeConfigNum(UsbDevice device) {
        return device.getActiveUsbConfigurationNumber();
    }

    // EnableQTConfig enables the hidden QuickTime Device configuration that will expose two new bulk endpoints.
// We will send a control transfer to the device via USB which will cause the device to disconnect and then
// re-connect with a new device configuration. Usually the usbmuxd will automatically enable that new config
// as it will detect it as the device's preferredConfig.
    public void enableQTConfig() throws InterruptedException, UnsupportedEncodingException, UsbException { // return self?
        String usbSerial = serialNumber;
        UsbDevice device = openDevice();
        // need find the device first

        boolean isValidated = USBUtil.isValidIosDeviceWithActiveQTConfig(device);
        if (isValidated) {
            logger.info("Skipping {} because it already has an active QT config", usbSerial);
            return;
        }
        sendQTConfigControlRequest(device);
        int i = 0;
        while (i <= 10) { // reOpen the device
            logger.info("Checking for active QT config for {}", serialNumber);
            Thread.sleep(500);
            // how to check device is ready?
            if (!device.getActiveUsbConfiguration().getUsbInterfaces().isEmpty()) {
                logger.info("device is ready and been opened?");
                break;
            }
            i++;
        }

        logger.info("QTConfig for {} activated", usbSerial);
    }

    private UsbDevice openUsbdevice() throws UnsupportedEncodingException, UsbException {
//        USBUtil.shareInstance().findUSBIOSDevices();

        List<UsbDevice> devices = USBUtil.shareInstance().findDevices();
        for (UsbDevice device1 : devices) {
            if (device1.getSerialNumberString().equalsIgnoreCase(this.serialNumber)) {
                logger.debug("find the right usb device");
                return device1;
            } else {
                // need close?
            }
        }
        logger.error("Could not open the usbdevice for {}",this.serialNumber);
        return null;
    }

//ReOpen creates a new Ios device, opening it using VID and PID, using the given context
    private IosDevice2 reOpenUsbdevice() throws UnsupportedEncodingException, UsbException {
        UsbDevice usbDevice = openUsbdevice();
        return new IosDevice2(usbDevice);

    }

    public UsbDevice openDevice() throws UnsupportedEncodingException, UsbException {
        String usbSerial = this.serialNumber;
        List<UsbDevice> devices = USBUtil.shareInstance().findDevices();
        UsbDevice usbDevice = null;
        for (UsbDevice device1 : devices) {
            var serial = device1.getSerialNumberString();
            if (serial!=null && serial.trim().equalsIgnoreCase(usbSerial)) {
                logger.debug("find the right usb device");
                usbDevice = device1;
            } else {
                // need close?
                logger.error("serial == null");
            }
        }
        logger.error("Could not open the usbdevice for {}",usbSerial);
        if (usbDevice == null) {
            logger.error("Unable to find device");
        }

        return usbDevice;
    }

    public void disableQTConfig() throws UnsupportedEncodingException, UsbException {
        String usbSerial = serialNumber;
        UsbDevice device = openDevice();
        boolean isValid = USBUtil.isValidIosDeviceWithActiveQTConfig(device);
        if (!isValid) {
            logger.info("Skipping {} because it is already deactivated", usbSerial);

        }
        int confignum = device.getActiveUsbConfigurationNumber();
        logger.info("Config is active: {}, QT config is: {}",confignum,qtConfigIndex);

        for(int i = 0; i< 20; i++) {
            sendQTDisableConfigControlRequest(device);
            logger.info("Resetting device config {}",i);

            UsbConfiguration usbConfiguration = device.getUsbConfiguration((byte) usbMuxConfigIndex);
            if (null == usbConfiguration) {
                logger.error("failed to disableQTConfig");
            }

        }
        confignum = device.getActiveUsbConfigurationNumber();
        logger.info("Config is active: {}, QT config is: {}",confignum, qtConfigIndex);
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

    // send control command to device
    public void sendQTConfigControlRequest(UsbDevice device) {

        UsbControlIrp irp = device.createUsbControlIrp(
                (byte) 0x40,
                (byte) 0x52,
                (short) 0x00,
                (short) 0x02
        );

        irp.setData(new byte[0]);
        try {
            device.syncSubmit(irp);
        } catch (UsbException e) {
            logger.error("Failed sending control transfer for enabling hidden QT config. Seems like this happens sometimes but it still works usually. ", e);
        }
        logger.info("Enabling QT config RC:{}", irp.getData());
    }

    public void sendQTDisableConfigControlRequest(UsbDevice device) {
        byte[] resp = {0};

        UsbControlIrp irp = device.createUsbControlIrp(
                (byte) 0x40,
                (byte) 0x52,
                (short) 0,
                (short) 0x00);
        irp.setData(resp);
        try {
            device.syncSubmit(irp);
        } catch (UsbException e) {
            logger.error("Failed sending control transfer disabling hidden QT config. ", e);
        }
        logger.info("Disabled QT config RC:{}", irp.getData()[0]);
    }



    static public List<IosDevice> findiOSdevices() throws UnsupportedEncodingException, UsbException {
        return USBUtil.shareInstance().findIOSDevices();
    }


    // video only first
    public void startWithConsumer() throws UnsupportedEncodingException, UsbException, InterruptedException {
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
        return  "IOSUSBDevice2 {" + '\n' +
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
