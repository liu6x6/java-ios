package com.xiao.ios.screencapture.usb;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.usb4java.*;

import javax.usb.UsbConfiguration;
import javax.usb.UsbDevice;

// usb lower level --libUSB
public class ListDevices {

    private static final Logger logger = LoggerFactory.getLogger("ListDevices");


    public static void main(String[] args) throws Exception {
        // Create the libusb context
        Context context = new Context();
        // Initialize the libusb context
        int result = LibUsb.init(context);
        if (result < 0) {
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
                    throw new LibUsbException(
                            "Unable to read device descriptor", result);
                }
                String msg = String.format("Bus %03d, Device %03d: Vendor %04x, Product %04x%n",
                        busNumber, address, descriptor.idVendor(),
                        descriptor.idProduct());
                logger.info(msg);
                dumpDevice(device);
            }
        } finally {
            // Ensure the allocated device list is freed
            LibUsb.freeDeviceList(list, true);
        }

        // Deinitialize the libusb context
        LibUsb.exit(context);
    }

    public static void dumpConfigurationDescriptors(final Device device,
                                                    final int numConfigurations) {
        for (byte i = 0; i < numConfigurations; i += 1) {
            final ConfigDescriptor descriptor = new ConfigDescriptor();
            final int result = LibUsb.getConfigDescriptor(device, i, descriptor);
            if (result < 0) {
                throw new LibUsbException("Unable to read config descriptor",
                        result);
            }
            try {
               logger.info("{}",descriptor.dump().replaceAll("(?m)^", "  "));
            } finally {
                // Ensure that the config descriptor is freed
                LibUsb.freeConfigDescriptor(descriptor);
            }
        }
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
        logger.info("=========== dump new device =======");
        logger.info("Device {}/{}", busNumber, address);

        // Dump port number if available
        final int portNumber = LibUsb.getPortNumber(device);
        if (portNumber != 0)
           logger.info("Connected to port: {}",  portNumber);

        // Dump parent device if available
        final Device parent = LibUsb.getParent(device);
        if (parent != null) {
            final int parentAddress = LibUsb.getDeviceAddress(parent);
            final int parentBusNumber = LibUsb.getBusNumber(parent);
           logger.info("Parent: {}/{}",parentBusNumber, parentAddress);
        }

        // Dump the device speed
       logger.info("Speed: {}", DescriptorUtils.getSpeedName(LibUsb.getDeviceSpeed(device)));

        // Read the device descriptor
        final DeviceDescriptor descriptor = new DeviceDescriptor();
        int result = LibUsb.getDeviceDescriptor(device, descriptor);
        if (result < 0) {
            throw new LibUsbException("Unable to read device descriptor",
                    result);
        }

        // Try to open the device. This may fail because user has no
        // permission to communicate with the device. This is not
        // important for the dumps, we are just not able to resolve string
        // descriptor numbers to strings in the descriptor dumps.
        DeviceHandle handle = new DeviceHandle();
        result = LibUsb.open(device, handle);
        if (result < 0) {
           logger.info("Unable to open device: {} Continuing without device handle.",
                    LibUsb.strError(result));
            handle = null;
        }

        // Dump the device descriptor
       logger.info(descriptor.dump(handle));

        // Dump all configuration descriptors
        dumpConfigurationDescriptors(device, descriptor.bNumConfigurations());

        // Close the device if it was opened
        if (handle != null) {
            LibUsb.close(handle);
        }
    }


    /**
     * Set specified configuration as active for given device using low-level api
     */
    public static void setActiveConfiguration(UsbDevice device, UsbConfiguration cfg) throws LibUsbException {
        DeviceList list = new DeviceList();
        LibUsb.getDeviceList(null, list);

        try {
            for (Device d : list) {
                DeviceDescriptor descriptor = new DeviceDescriptor();
                LibUsb.getDeviceDescriptor(d, descriptor);
                if (descriptor.idVendor() == device.getUsbDeviceDescriptor().idVendor() &&
                        descriptor.idProduct() == device.getUsbDeviceDescriptor().idProduct()) {
                    Context context = new Context();
                    LibUsb.init(context);
                    DeviceHandle handle = new DeviceHandle();
                    LibUsb.open(d, handle);
                    LibUsb.setConfiguration(handle, cfg.getUsbConfigurationDescriptor().bConfigurationValue());
                    LibUsb.close(handle);
                    LibUsb.exit(context);
                    return;
                }
            }
        } finally {
            LibUsb.freeDeviceList(list, true);
        }
    }
}
