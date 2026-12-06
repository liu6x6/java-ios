package com.xiao.ios.screencapture.usb;

import com.xiao.ios.screencapture.IosDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.usb.*;
import java.io.UnsupportedEncodingException;
import java.util.LinkedList;
import java.util.List;

import org.javatuples.Pair;
import org.usb4java.javax.Services;


// this is using the new java4usb API
// it's using the usbDevice

public class USBUtil {
    private static final Logger logger = LoggerFactory.getLogger(USBUtil.class);
    private static final byte USB_MUX_SUBCLASS = (byte)0xfe;
    private static final byte QUICKTIME_SUBCLASS = (byte)0x2A;

    public static USBUtil shareInstance() {
        return new USBUtil();
    }

    public void dumpDevice1() throws UsbException, UnsupportedEncodingException {
        final UsbServices services = UsbHostManager.getUsbServices();
        logger.info("USB Service Implementation: {}", services.getImpDescription());
        logger.info("Implementation version: {}", services.getImpVersion());
        logger.info("Service API version: {}", services.getApiVersion());
        // Dump the root USB hub
        dumpDevice(services.getRootUsbHub());
    }

    private static void dumpName(final UsbDevice device) throws UnsupportedEncodingException, UsbException {

        final UsbDeviceDescriptor desc = device.getUsbDeviceDescriptor();
        final byte iManufacturer = desc.iManufacturer();
        final byte iProduct = desc.iProduct();
        if (iManufacturer == 0 || iProduct == 0) return;
        String manufacturer = device.getString(iManufacturer);
        String product = device.getString(iProduct);
        // Dump the device name
        logger.info("manufacturer {} - product {}", manufacturer, product);
    }

    private static void dumpDevice(final UsbDevice device) throws UnsupportedEncodingException, UsbException {
        // Dump information about the device itself
        logger.info("{}", device);
        final UsbPort port = device.getParentUsbPort();
        if (port != null) {
            logger.info("Connected to port: {}", port.getPortNumber());
            logger.info("Parent: {}", port.getUsbHub());
        }

        // Dump device descriptor
        logger.info("{}", device.getUsbDeviceDescriptor());

        // Process all configurations
        for (Object configuration : device.getUsbConfigurations()) {
            if (configuration instanceof UsbConfiguration usbConfiguration) {
                logger.info("{}", usbConfiguration.getUsbConfigurationDescriptor());
                for (Object face : usbConfiguration.getUsbInterfaces()) {
                    if (face instanceof UsbInterface usbInterface) {
                        logger.info("{}", usbInterface.getUsbInterfaceDescriptor());
                    }
                }
            }
        }
        dumpName(device);

        // Dump child devices if device is a hub
        if (device.isUsbHub()) {
            final UsbHub hub = (UsbHub) device;
            for (Object object : hub.getAttachedUsbDevices()) {
                if (object instanceof UsbDevice usbDevice) {
                    dumpDevice(usbDevice);
                }
            }
        }
    }

    public List<UsbDevice> findDevices() throws UsbException, UnsupportedEncodingException {
        UsbServices services = new Services();
        UsbHub hub = services.getRootUsbHub();
        return findDevices(hub);
    }

    public List<UsbDevice> findDevices(UsbHub hub) throws UsbException, UnsupportedEncodingException {
        List<UsbDevice> deviceList = new LinkedList<>();

        for (UsbDevice device : (List<UsbDevice>) hub.getAttachedUsbDevices()) {
            UsbDeviceDescriptor desc = device.getUsbDeviceDescriptor();
            String serialNumber = device.getSerialNumberString();
            logger.info("{} - {}", device, desc);
            logger.info("serialNumber = {} manufacture = {} product = {}", serialNumber, device.getManufacturerString(), device.getProductString());

            if (device.isUsbHub()) {
                UsbHub h = (UsbHub) device;
                List<UsbDevice> deviceList1 = findDevices(h);
                deviceList.addAll(deviceList1);
            } else {
                deviceList.add(device);
            }
        }
        return deviceList;
    }

    public UsbDevice findDevice(UsbHub hub, short vendorId, short productId) {
        for (UsbDevice device : (List<UsbDevice>) hub.getAttachedUsbDevices()) {
            UsbDeviceDescriptor desc = device.getUsbDeviceDescriptor();
            if (desc.idVendor() == vendorId && desc.idProduct() == productId) return device;
            if (device.isUsbHub()) {
                device = findDevice((UsbHub) device, vendorId, productId);
                if (device != null) return device;
            }
        }
        return null;
    }

    public static Pair<Integer, Integer> findConfigurations(UsbDevice usbDevice) {
        int muxConfigIndex = -1;
        int qtConfigIndex = -1;
        List<?> usbConfigurations = usbDevice.getUsbConfigurations();
        for (Object configuration : usbConfigurations) {
            if (configuration instanceof UsbConfiguration usbConfiguration) {

                if (isMuxConfig(usbConfiguration) && !isQtConfig(usbConfiguration)) {
                    UsbConfigurationDescriptor c =  usbConfiguration.getUsbConfigurationDescriptor();
                    muxConfigIndex = c.bNumInterfaces();
                }
                if (isQtConfig(usbConfiguration)) {
                    UsbConfigurationDescriptor c =  usbConfiguration.getUsbConfigurationDescriptor();
                    qtConfigIndex = c.bNumInterfaces();
                }
            }
        }
        return new Pair<>(muxConfigIndex, qtConfigIndex);
    }

    public static boolean isQtConfig(UsbConfiguration configuration) {
        Pair<Boolean, Integer> res = findInterfaceForSubclass(configuration, QUICKTIME_SUBCLASS);
        return res.getValue0();
    }

    public static boolean isMuxConfig(UsbConfiguration configuration) {
        Pair<Boolean, Integer> res = findInterfaceForSubclass(configuration, USB_MUX_SUBCLASS);
        return res.getValue0();
    }

    public static Pair<Boolean, Integer> findInterfaceForSubclass(UsbConfiguration configuration, byte subClass) {
        boolean isVendorClass = false;
        for (Object face : configuration.getUsbInterfaces()) {
            if (face instanceof UsbInterface usbInterface) {
                for (Object alt : usbInterface.getSettings()) {
                    if (alt instanceof UsbInterface settingInterface) {
                        UsbInterfaceDescriptor usbInterfaceDescriptor = settingInterface.getUsbInterfaceDescriptor();
                        byte c1 = usbInterfaceDescriptor.bInterfaceClass();
                        byte c2 = usbInterfaceDescriptor.bInterfaceSubClass();
                        isVendorClass = (c1 == (byte) 0xff);
                        boolean isCorrectSubClass = (c2 ==  subClass);
                        logger.info("alt = {}", alt);
                        if (isVendorClass && isCorrectSubClass) {
                            return new Pair<>(true, usbInterface.getNumSettings());
                        }
                    }
                }
            }
        }
        return new Pair<>(false, -1);
    }

    // use the serialNumber to find the USB device
    public UsbDevice findIPhoneDevice(String udid) throws UnsupportedEncodingException, UsbException {
        UsbDevice usbDevice;
        List<UsbDevice> list = findDevices();
        for (UsbDevice d : list) {
            if (d.getSerialNumberString().trim().equalsIgnoreCase(udid)) {
                usbDevice = d;
                return usbDevice;
            }
        }
        logger.error("Could not find iDevice by serialNumber = {}", udid);
        return null;
    }

    public boolean isValidIosDevice(UsbDevice  device) {
        int muxConfigIndex = findConfigurations(device).getValue0();
        return muxConfigIndex != -1;
    }

    public static boolean isValidIosDeviceWithActiveQTConfig(UsbDevice device) {
        Pair<Integer,Integer> pair = findConfigurations(device);
        int qtConfigIndex = pair.getValue1();
        return qtConfigIndex != -1;
    }

    // activate the
    public void activate() {

    }

    public void deActivate() {

    }

    // just find usb device
    public List<UsbDevice> findUSBIOSDevices() throws UnsupportedEncodingException, UsbException {
        List<UsbDevice> devices = USBUtil.shareInstance().findDevices();
        List<UsbDevice> iosDevices = new LinkedList<>();

        for (UsbDevice usbDevice: devices) {
            boolean isIOSdevice = USBUtil.shareInstance().isValidIosDevice(usbDevice);
            if (isIOSdevice) {
                iosDevices.add(usbDevice);
            }
        }

        return iosDevices;
    }

    public UsbDevice findUsbdevice(String deviceId) throws UnsupportedEncodingException, UsbException {
        List<UsbDevice> list = findUSBIOSDevices();
        if (list.isEmpty()) {
            logger.error("failed to get usb devices");
            return null;
        }
        for (UsbDevice device: list) {
            if (device.getSerialNumberString().equalsIgnoreCase(deviceId)) {
                return device;
            }
        }
        logger.error("failed to find usb device {}",deviceId);
        return null;
    }

    // find iOSdevices
    public List<IosDevice> findIOSDevices() throws UnsupportedEncodingException, UsbException {
        List<UsbDevice> devices = USBUtil.shareInstance().findDevices();
        List<UsbDevice> iosDevices = new LinkedList<>();

        for (UsbDevice usbDevice: devices) {
            boolean isIOSdevice = USBUtil.shareInstance().isValidIosDevice(usbDevice);
            if (isIOSdevice) {
                iosDevices.add(usbDevice);
            }
        }

        return mapToIosDevice(iosDevices);
    }

    public List<IosDevice> mapToIosDevice(List<UsbDevice> usbDeviceList) throws UnsupportedEncodingException, UsbException {
        List<IosDevice> list = new LinkedList<>();
        for (UsbDevice usb : usbDeviceList) {
            if (USBUtil.shareInstance().isValidIosDevice(usb)) {
                Pair<Integer, Integer> p =   USBUtil.shareInstance().findConfigurations(usb);
                int muxConfigIndex = p.getValue0();
                int qtConfigIndex = p.getValue1();

                String serialNumber = usb.getSerialNumberString().trim();
                UsbDeviceDescriptor usbDeviceDescriptor = usb.getUsbDeviceDescriptor();
                short vid = usbDeviceDescriptor.idVendor();
                short pid = usbDeviceDescriptor.idProduct();
                String usbInfo = usb.toString();

                IosDevice iosDevice = new IosDevice(serialNumber,usb.getProductString(),muxConfigIndex,qtConfigIndex,vid,pid,usbInfo);

                list.add(iosDevice);
            }
        }
        return list;
    }

    public static UsbDevice openDevice(IosDevice iosDevice) throws UnsupportedEncodingException, UsbException {
        String usbSerial = iosDevice.serialNumber;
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
        logger.error("Could not open the usbDevice for {}",usbSerial);
        if (usbDevice == null) {
            logger.error("Unable to find device");
        }

        return usbDevice;
    }


}
