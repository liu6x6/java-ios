package com.xiao.ios.screencapture.usb;

import com.xiao.ios.screencapture.IosDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.usb4java.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import org.javatuples.Pair;


// this is still using the old API libusb
// we should only use the Device not the usbDevice
public class LibUSBUtil {

    private static final Logger logger = LoggerFactory.getLogger(LibUSBUtil.class);

    public static final byte QUICKTIME_SUBCLASS = 0x2A;
    private static final byte USB_MUX_SUBCLASS = (byte) 0xfe;
    private static final byte CLASS_VENDOR_SPEC = (byte)0xff;
    private static final byte IN_ENDPOINT = (byte) 0x83;
    private static final byte OUT_ENDPOINT = 0x03;

    private static final String UNABLE_TO_READ_DESCRIPTOR = "Unable to read device descriptor";

    private static final int TIMEOUT = 1000;

    public static LibUSBUtil shareInstance() {
        return new LibUSBUtil();
    }


    public static List<Device> getAllDevices() {
        Context context = new Context();
        int result = LibUsb.init(context);
        if (result < 0) {
            logger.error("Unable to init libUSB");
            throw new LibUsbException("Unable to initialize libusb", result);
        }

        // Read the USB device list
        DeviceList list = new DeviceList();
        result = LibUsb.getDeviceList(context, list);
        if (result < 0) {
            throw new LibUsbException("Unable to get device list", result);
        }

        ArrayList<Device> devices = new ArrayList<>();
        for (Device device : list) {
            devices.add(device);
        }

        LibUsb.freeDeviceList(list, true);
        LibUsb.exit(context);
        return devices;
    }

    public static void listAllDevices() {
        Context context = new Context();
        int result = LibUsb.init(context);
        if (result < 0) {
            logger.error("Unable to init libUSB");
            throw new LibUsbException("Unable to initialize libusb", result);
        }

        // Read the USB device list
        DeviceList list = new DeviceList();
        result = LibUsb.getDeviceList(context, list);
        if (result < 0) {
            throw new LibUsbException("Unable to get device list", result);
        }

        try {
            // Iterate over all devices and list them
            for (Device device : list) {
                int address = LibUsb.getDeviceAddress(device);
                int busNumber = LibUsb.getBusNumber(device);
                DeviceDescriptor descriptor = new DeviceDescriptor();
                result = LibUsb.getDeviceDescriptor(device, descriptor);
                if (result < 0) {
                    throw new LibUsbException(UNABLE_TO_READ_DESCRIPTOR, result);
                }
                String msg = String.format("Bus %03d, Device %03d: Vendor %04x, Product %04x%n",
                        busNumber, address, descriptor.idVendor(),
                        descriptor.idProduct());
                logger.info("{}", msg);
                dumpDevice(device);
                mapToIosDevice(device);
            }


        } finally {
            // Ensure the allocated device list is free
            LibUsb.freeDeviceList(list, true);
        }

        // Deinitialize the libusb context
        LibUsb.exit(context);
    }

    /**
     * Dumps the specified device to stdout.
     *
     * @param device The device to dump.
     */
    public static void dumpDevice(final Device device) {
        // Dump device address and bus number
        final int address = LibUsb.getDeviceAddress(device);
        final int busNumber = LibUsb.getBusNumber(device);
        logger.info("Device {}/{}", busNumber, address);

        // Dump port number if available
        final int portNumber = LibUsb.getPortNumber(device);
        if (portNumber != 0)
            logger.info("Connected to port: {}", portNumber);

        // Dump parent device if available
        final Device parent = LibUsb.getParent(device);
        if (parent != null) {
            final int parentAddress = LibUsb.getDeviceAddress(parent);
            final int parentBusNumber = LibUsb.getBusNumber(parent);
            logger.info("Parent: {} {}", parentBusNumber, parentAddress);
        }

        // Read the device descriptor
        final DeviceDescriptor descriptor = new DeviceDescriptor();
        int result = LibUsb.getDeviceDescriptor(device, descriptor);
        if (result < 0) {
            throw new LibUsbException(UNABLE_TO_READ_DESCRIPTOR, result);
        }

        // Try to open the device. This may fail because user has no
        // permission to communicate with the device. This is not
        // important for the dumps, we are just not able to resolve string
        // descriptor numbers to strings in the descriptor dumps.
        DeviceHandle handle = new DeviceHandle();
        result = LibUsb.open(device, handle);
        if (result < 0) {
            logger.info("Unable to open device: {}. Continuing without device handle.", result);
            handle = null;
        }

        String descriptorDump = descriptor.dump(handle);
        logger.debug("Descriptor dump: {}", descriptorDump);
        // Dump all configuration descriptors
        dumpConfigurationDescriptors(device, descriptor.bNumConfigurations());

        // Close the device if it was opened
        if (handle != null) {
            LibUsb.close(handle);
        }
    }

    public static void dumpConfigurationDescriptors(final Device device, final int numConfigurations) {
        for (byte i = 0; i < numConfigurations; i++ ) {
            final ConfigDescriptor descriptor = new ConfigDescriptor();
            final int result = LibUsb.getConfigDescriptor(device, i, descriptor);
            if (result < 0) {
                throw new LibUsbException("Unable to read config descriptor",
                        result);
            }
            try {
                dumpInterface(descriptor);
            } finally {
                // Ensure that the config descriptor is freed
                LibUsb.freeConfigDescriptor(descriptor);
            }
        }
    }

    public static void dumpInterface(ConfigDescriptor descriptor) {
       byte num = descriptor.bNumInterfaces();
        Interface[] iface = descriptor.iface();
        logger.info("there are {} of interface",num);
        for (Interface face: iface) {
            logger.info("interface dump = {}", face);
            InterfaceDescriptor[] interfaceDescriptors = face.altsetting();
            for (InterfaceDescriptor i : interfaceDescriptors) {
                logger.info("InterfaceDescriptor dump class={} subClass={} ", i.bInterfaceClass(), i.bInterfaceSubClass());
            }
        }
    }

    public static String getSerialNumber(Device device){
        DeviceDescriptor descriptor = new DeviceDescriptor();
        LibUsb.getDeviceDescriptor(device, descriptor);
        byte index = descriptor.iSerialNumber();

        DeviceHandle deviceHandle = new DeviceHandle();
        LibUsb.open(device, deviceHandle);

        String sSerialNumber = LibUsb.getStringDescriptor(deviceHandle, index);
        logger.info("device SerialNumber = {}", sSerialNumber);
        LibUsb.close(deviceHandle);
        return sSerialNumber;
    }

    public static IosDevice mapToIosDevice(Device device) {
        DeviceDescriptor descriptor = new DeviceDescriptor();
        LibUsb.getDeviceDescriptor(device, descriptor);
        byte index = descriptor.iSerialNumber();

        DeviceHandle deviceHandle = new DeviceHandle();
        LibUsb.open(device, deviceHandle);

        String sSerialNumber = LibUsb.getStringDescriptor(deviceHandle, index);
        logger.info("device SerialNumber = {}", sSerialNumber);
        LibUsb.close(deviceHandle);
        return new IosDevice(sSerialNumber);

    }

    public static List<IosDevice> mapToIosDevices(List<Device> deviceList) {
        ArrayList<IosDevice> list = new ArrayList<>();
        for (Device device : deviceList) {
           IosDevice iosDevice = mapToIosDevice(device);
           list.add(iosDevice);
        }
        return list;
    }


    public static List<IosDevice> findIOSDevices() {
        List<IosDevice> iosDevices = new LinkedList<>();

        Context context = new Context();
        int result = LibUsb.init(context);
        if (result < 0) {
            logger.error("Unable to init libUSB");
            throw new LibUsbException("Unable to initialize libusb", result);
        }

        // Read the USB device list
        DeviceList list = new DeviceList();
        result = LibUsb.getDeviceList(context, list);
        if (result < 0) {
            throw new LibUsbException("Unable to get device list", result);
        }

        for (Device device : list) {
            if ( isValidIosDevice(device)) {
                iosDevices.add(mapToIosDevice(device));
            }
        }

        LibUsb.freeDeviceList(list, true);
        LibUsb.exit(context);

        return iosDevices;
    }

    public static IosDevice findiOSdevice(String deviceId) {
        List<IosDevice> iosDevices  = findIOSDevices();
        for (IosDevice device : iosDevices) {
            if (device.serialNumber.equalsIgnoreCase(deviceId.replace("-",""))){
                return device;
            }
        }
        return null;
    }


    public static Pair<Integer,Integer> findConfigurations(Device device) {
        int muxConfigIndex = -1;
        int qtConfigIndex = -1;

        final DeviceDescriptor deviceDescriptor = new DeviceDescriptor();
        int result = LibUsb.getDeviceDescriptor(device, deviceDescriptor);
        if (result < 0) {
            throw new LibUsbException(UNABLE_TO_READ_DESCRIPTOR, result);
        }

        byte count = deviceDescriptor.bNumConfigurations();
        for (byte i = 0; i < count; i++ ) {
            final ConfigDescriptor configDescriptor = new ConfigDescriptor();
            final int result1 = LibUsb.getConfigDescriptor(device, i, configDescriptor);
            if (result1 < 0) {
                logger.error("could not get ConfigDescriptor for count {}",i);
                continue;
//                throw new LibUsbException("Unable to read config descriptor", result1);
            }

            if (isQtConfig(configDescriptor) && !isMuxConfig(configDescriptor)) {
                qtConfigIndex = i;
                logger.info("Found MuxConfig {} for Device {}", muxConfigIndex, deviceDescriptor);
            }
            if (isMuxConfig(configDescriptor)) {
                muxConfigIndex = i;
                logger.info("Found QTConfig {} for Device {}", qtConfigIndex, deviceDescriptor);
            }
        }
        return new Pair<>(muxConfigIndex,qtConfigIndex);
    }

    public static boolean isQtConfig(ConfigDescriptor configuration) {
        Pair<Boolean, Integer> res = findInterfaceForSubclass(configuration, QUICKTIME_SUBCLASS);
        return res.getValue0();
    }

    public static  boolean isMuxConfig(ConfigDescriptor configuration) {
        Pair<Boolean, Integer> res = findInterfaceForSubclass(configuration, USB_MUX_SUBCLASS);
        return res.getValue0();
    }

    public static Pair<Boolean, Integer> findInterfaceForSubclass(ConfigDescriptor configuration, byte subClass) {

        Interface[] interfaces = configuration.iface();
        for (byte i = 0; i < interfaces.length; i += 1) {
            Interface iface = interfaces[i];
            InterfaceDescriptor[] altsettings = iface.altsetting();
            for (byte j = 0; j < altsettings.length; j +=1) {
                InterfaceDescriptor alt = altsettings[j];
                boolean isVendorClass = alt.bInterfaceClass() == CLASS_VENDOR_SPEC;
                boolean isCorrectSubClass = alt.bInterfaceSubClass() == subClass;
                if (isVendorClass && isCorrectSubClass) {
                    return new Pair<>(true,iface.numAltsetting());
                }
            }
        }

        return new Pair<>(false, -1);
    }

    public static boolean isValidIosDevice(Device device) {
        try {
            int muxConfigIndex = findConfigurations(device).getValue0();
            return muxConfigIndex != -1;
        } catch (LibUsbException e) {
            logger.error("not iOS device " + device.toString());
        }
       return false;
    }

    public static boolean isValidIosDeviceWithActiveQTConfig(Device device) {
        int qtConfigIndex = findConfigurations(device).getValue1();
        return qtConfigIndex != -1;
    }

    public static Device openDevice(IosDevice iosDevice,Context context) {
        String usbSerial = iosDevice.serialNumber;
        Device foundDevice = null;

        // Read the USB device list
        DeviceList list = new DeviceList();
        int result = LibUsb.getDeviceList(context, list);
        if (result < 0) {
            throw new LibUsbException("Unable to get device list", result);
        }

        for (Device device : list) {
            String s =  getSerialNumber(device);
            if (usbSerial.equals(s)) {
                foundDevice = device;
                break;
            }
        }
        LibUsb.freeDeviceList(list, true);

        return foundDevice;
    }



    /*
     * EnableQTConfig enables the hidden QuickTime Device configuration that will expose two new bulk endpoints.
     * We will send a control transfer to the device via USB which will cause the device to disconnect and then
     * re-connect with a new device configuration. Usually the usbmuxd will automatically enable that new config
     * as it will detect it as the device's preferredConfig.
     */
    public static void enableQTConfig(IosDevice iosDevice) throws InterruptedException {
        String serialNumber = iosDevice.serialNumber;

        Context context = new Context();
        int result = LibUsb.init(context);
        if (result < 0) {
            logger.error("Unable to init libUSB");
            throw new LibUsbException("Unable to initialize libusb", result);
        }

        Device device = LibUSBUtil.openDevice(iosDevice,context);

        boolean isValided = LibUSBUtil.isValidIosDeviceWithActiveQTConfig(device);
        if (isValided) {
            logger.info("Skipping {} because it already has an active QT config", serialNumber);
            return;
        }

        DeviceHandle handle = new DeviceHandle();
        result = LibUsb.open(device, handle);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to open USB device", result);
        }

        sendQTConfigControlRequest(handle);
        int i = 0;
        while (i <= 10) { // reOpen the device
            i ++;
            logger.info("Checking for active QT config for {}", serialNumber);
            Thread.sleep(500);
            IosDevice device1 = iosDevice.reOpen(context);
            if (device1 == null) {
                logger.error("device is not ready");
            } else  {
                logger.error("device is ready and been opened");
                break;
            }
        }

        LibUsb.exit(context);

        logger.info("QTConfig for {} activated", serialNumber);
    }

    public static void disableQTConfig(IosDevice iosDevice) {
        String usbSerial = iosDevice.serialNumber;

        Context context = new Context();
        int result = LibUsb.init(context);
        if (result < 0) {
            logger.error("Unable to init libUSB");
            throw new LibUsbException("Unable to initialize libusb", result);
        }

        Device device = openDevice(iosDevice,context);
        boolean isValid = LibUSBUtil.isValidIosDeviceWithActiveQTConfig(device);
        if (!isValid) {
            logger.info("Skipping {} because it is already deactivated", usbSerial);
        }

        DeviceHandle handle = new DeviceHandle();

        result = LibUsb.open(device, handle);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to open USB device", result);
        }
        int confignum =  LibUSBUtil.activeConfigNum(handle); //device.getActiveUsbConfigurationNumber();
        logger.info("Config is active: {}, QT config is: {}",confignum,iosDevice.qtConfigIndex);

        for(int i = 0; i< 20; i++) {
            sendQTDisableConfigControlRequest(device);
            logger.info("Resetting device config {}",i);

//            UsbConfiguration usbConfiguration = device.getUsbConfiguration((byte) usbMuxConfigIndex);
//            if (null == usbConfiguration) {
//                logger.error("failed to disableQTConfig");
//            }

        }

    }

    public static void sendQTConfigControlRequest(DeviceHandle handle) { // init method

        byte requestType = (byte) 0x40;  // Request type
        byte request = (byte) 0x52;      // Request code
        short value = (short) 0x00;      // Value parameter
        short index = (short) 0x02;      // Index parameter

        ByteBuffer buffer = ByteBuffer.allocateDirect(1);
//        buffer.put(new byte[] {0});
//        buffer.rewind();

        int transfered = LibUsb.controlTransfer(handle,
                requestType,
                request,
                value,
                index,
                buffer,
                1000);

        if (transfered < 0) {
            logger.error("1 Failed sending control transfer for enabling hidden QT config. Seems like this happens sometimes but it still works usually.");
//            throw new LibUsbException("Control transfer failed", transfered);
        }

        logger.info("enabled QT config RC:{}", transfered);
    }

    public static void sendQTDisableConfigControlRequest(Device device) {
        DeviceHandle handle = new DeviceHandle();
        int result = LibUsb.open(device, handle);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to open USB device", result);
        }

        ByteBuffer buffer = ByteBuffer.allocateDirect(4);


        int transfered = LibUsb.controlTransfer(handle,
                (byte) 0x40,
                (byte) 0x52,
                (short) 0,
                (short) 0,
                buffer,
                1000);
        if (transfered < 0) {
            logger.error("Failed sending  control transfer for disabling hidden QT config");
//            throw new LibUsbException("Control transfer failed", transfered);
        }

        LibUsb.close(handle);
        logger.info(transfered + " bytes sent");

        logger.info("Disabled QT config RC:{}", transfered);
    }

    public static void write(DeviceHandle handle, byte[] data) {
        ByteBuffer buffer = BufferUtils.allocateByteBuffer(data.length);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(data);
        IntBuffer transferred = BufferUtils.allocateIntBuffer();
        int result = LibUsb.bulkTransfer(handle, OUT_ENDPOINT, buffer,
                transferred, TIMEOUT);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to send data", result);
        }
        logger.info("{} bytes sent to device", transferred.get());
    }

    /**
     * Reads some data from the device.
     *
     * @param handle
     *            The device handle.
     * @param size
     *            The number of bytes to read from the device.
     * @return The read data.
     */
    public static ByteBuffer read(DeviceHandle handle, int size) {
        ByteBuffer buffer = BufferUtils.allocateByteBuffer(size).order(
                ByteOrder.LITTLE_ENDIAN);
        IntBuffer transferred = BufferUtils.allocateIntBuffer();
        int result = LibUsb.bulkTransfer(handle, IN_ENDPOINT, buffer,
                transferred, TIMEOUT);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to read data", result);
        }
        logger.info("{} bytes read from device", transferred.get());
        return buffer;
    }

    public static int activeConfigNum(DeviceHandle deviceHandle )  {
        IntBuffer config = BufferUtils.allocateIntBuffer();

        int result = LibUsb.getConfiguration(deviceHandle, config);
        if (result != LibUsb.SUCCESS) {
            logger.error("Failed to get active configuration: {}",result);
            throw new RuntimeException("Failed to get active configuration: " + LibUsb.strError(result));
        }

        return config.get(0);
    }
}
