package com.xiao.ios.screencapture;

import com.xiao.ios.screencapture.Interfaces.UsbDataReceiver;
import com.xiao.ios.screencapture.Interfaces.UsbWriter;

import com.xiao.ios.screencapture.usb.LibUSBUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.usb4java.*;

import javax.usb.UsbDevice;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.concurrent.BlockingQueue;

public class UsbAdapter implements UsbWriter {

    public class ClaimInterface {
        int ifaceIndex;
        byte inboundBulkEndpointAddress;
        byte outboundBulkEndpointAddress;

        // Implement the logic for setting ifaceIndex and endpoint addresses

        public ClaimInterface(DeviceHandle handle, Device usbDevice) throws LibUsbException {
            DeviceDescriptor descriptor = new DeviceDescriptor();
            LibUsb.getDeviceDescriptor(usbDevice, descriptor);

            for (byte i = 0; i < descriptor.bNumConfigurations(); i++) {
                ConfigDescriptor config = new ConfigDescriptor();
                LibUsb.getConfigDescriptor(usbDevice, i, config);

                for (int j = 0; j < config.bNumInterfaces(); j++) {
                    Interface iface = config.iface()[j];
                    InterfaceDescriptor ifaceDescriptor = iface.altsetting()[0];
                    if (isQuickTimeInterface(ifaceDescriptor)) {
                        ifaceIndex = ifaceDescriptor.bInterfaceNumber();

                        for (EndpointDescriptor endpoint : ifaceDescriptor.endpoint()) {
                            if ((endpoint.bEndpointAddress() & LibUsb.ENDPOINT_DIR_MASK) == LibUsb.ENDPOINT_IN) {
                                inboundBulkEndpointAddress = endpoint.bEndpointAddress();
                            } else if ((endpoint.bEndpointAddress() & LibUsb.ENDPOINT_DIR_MASK) == LibUsb.ENDPOINT_OUT) {
                                outboundBulkEndpointAddress = endpoint.bEndpointAddress();
                            }
                        }

                        int result = LibUsb.claimInterface(handle, ifaceIndex);
                        if (result != LibUsb.SUCCESS) {
                            throw new LibUsbException("Unable to claim interface", result);
                        }

                        return;
                    }
                }
            }

            throw new RuntimeException("QuickTime interface not found");
        }

        private boolean isQuickTimeInterface(InterfaceDescriptor ifaceDescriptor) {
            // Implement your logic to identify the QuickTime interface
            return ifaceDescriptor.bInterfaceClass() == (byte)0xff
                    && ifaceDescriptor.bInterfaceSubClass() == LibUSBUtil.QUICKTIME_SUBCLASS;
        }

        public int getIfaceIndex() {
            return ifaceIndex;
        }

        public byte getInboundBulkEndpointAddress() {
            return inboundBulkEndpointAddress;
        }

        public byte getOutboundBulkEndpointAddress() {
            return outboundBulkEndpointAddress;
        }
    }

    private static Logger logger = LoggerFactory.getLogger(UsbAdapter.class);

    private boolean dump;
    private OutputStream dumpOutWriter;
    private OutputStream dumpInWriter;
    private EndpointDescriptor outEndpoint;


    /** The ADB input endpoint of the Samsung Galaxy Nexus. */
    private static final byte IN_ENDPOINT = (byte) 0x83;
    /** The ADB output endpoint of the Samsung Galaxy Nexus. */
    private static final byte OUT_ENDPOINT = 0x03;

    /** The communication timeout in milliseconds. */
    private static final int TIMEOUT = 5000;


    // write data to usb endpoint
    public void writeDataToUsb(byte[] bytes)  {
        IntBuffer transferred = BufferUtils.allocateIntBuffer();

        int result = LibUsb.bulkTransfer(
                // Your USB device handle
                null,
                outEndpoint.bEndpointAddress(),
                ByteBuffer.wrap(bytes),
                transferred,
                1000
        );

        if (result != LibUsb.SUCCESS) {
            logger.error("Error during transfer of data to USB");
            throw new LibUsbException("Unable to send data", result);
        }

//        if (result < 0) {
//            logger.error("Failed sending to USB: " + LibUsb.strError(result));
//        }

        // write the bytes to usb endpoint
        if (dump && dumpOutWriter != null ) {
            try {
                dumpOutWriter.write(bytes);
            }catch (Exception e) {
                logger.error("Could not write file");
            }
        }
    }

    public static ByteBuffer read(DeviceHandle handle, int size)  {
        ByteBuffer buffer = BufferUtils.allocateByteBuffer(size).order(
                ByteOrder.LITTLE_ENDIAN);
        IntBuffer transferred = BufferUtils.allocateIntBuffer();
        int result = LibUsb.bulkTransfer(handle, IN_ENDPOINT, buffer,
                transferred, TIMEOUT);
        if (result != LibUsb.SUCCESS) {
            throw new LibUsbException("Unable to read data", result);
        }
       logger.debug("Get {} bytes read from device",transferred.get());
        return buffer;
    }

// TBD
//    public void startReading(IosDevice2 device, UsbDataReceiver receiver, BlockingQueue<Object> stopSignal) throws Exception {
//        Context context = new Context(); // how to close this context?
//        logger.info("{} - {}, {}, {}", context, device, receiver, stopSignal);
//
//        DeviceHandle handle = new DeviceHandle();
//
//        try {
//
//
//            UsbDevice usbDevice =  device.openDevice();
//            if (usbDevice == null) {
//                logger.error("Unable to open device.");
//            }
//
//            int configNum = activeConfigNum(handle);
//            logger.debug("Config is active: {}, QT config is: {}", configNum, device.qtConfigIndex);
//
//
//            // TBD
//            ClaimInterface claimInterface = new ClaimInterface(handle,usbDevice);
//            result = LibUsb.claimInterface(handle, device.qtConfigIndex);
//
//            if (result != LibUsb.SUCCESS) {
//                logger.error("Could not get Quicktime Interface");
//                throw new LibUsbException("Unable to claim interface.", result);
//            }
//
//            // Clear features on the bulk endpoints
////            clearFeature(usbDevice, handle, claimInterface.inboundBulkEndpointAddress, claimInterface.outboundBulkEndpointAddress);
//
//            // Setup streams and start reading
//            byte[] lengthBuffer = new byte[4];
//            ByteBuffer buffer = ByteBuffer.wrap(lengthBuffer);
//
//            while (stopSignal.isEmpty()) {
//                IntBuffer transferred_buffer = BufferUtils.allocateIntBuffer();
//
//                int transferred = LibUsb.bulkTransfer(handle, claimInterface.inboundBulkEndpointAddress, buffer, transferred_buffer,TIMEOUT);
//
//                if (transferred < 0) {
//                    logger.error("Failed reading 4 bytes length, only received: {}", transferred);
//                    stopSignal.add(new Object()); // Signal to stop
//                    break;
//                }
//
//                int length = buffer.getInt() - 4; // Subtract header length
//                byte[] dataBuffer = new byte[length];
//
//                transferred = LibUsb.bulkTransfer(handle, claimInterface.inboundBulkEndpointAddress, ByteBuffer.wrap(dataBuffer), transferred_buffer,1000);
//
//                if (transferred < 0) {
//                    logger.error("Failed reading payload, only received: {}/{} bytes", transferred, length);
//                    stopSignal.add(new Object()); // Signal to stop
//                    break;
//                }
//
//                if (dump && dumpInWriter != null) {
//                    dumpInWriter.write(dataBuffer);
//                }
//
//                receiver.receiveData(dataBuffer);
//            }
//
//        } catch (Exception e) {
//
//        }
//    }

    //StartReading claims the AV Quicktime USB Bulk endpoints and starts reading until a stopSignal is sent.
    //Every received data is added to a frame extractor and when it is complete, sent to the UsbDataReceiver.
    public void startReading(IosDevice device, UsbDataReceiver receiver, BlockingQueue<Object> stopSignal) throws Exception {
        Context context = new Context(); // how to close this context?
        logger.info("{} - {}, {}, {}", context, device, receiver, stopSignal);

        DeviceHandle handle = new DeviceHandle();

        try {
            int result = LibUsb.init(context);
            if (result != LibUsb.SUCCESS) {
                throw new LibUsbException("Unable to initialize libusb.", result);
            }

            Device usbDevice = device.openDevice(context);
            if (usbDevice == null) {
                throw new LibUsbException("Unable to open device.", result);
            }

            int configNum = LibUSBUtil.activeConfigNum(handle);
            logger.debug("Config is active: {}, QT config is: {}", configNum, device.qtConfigIndex);


        // TBD
            ClaimInterface claimInterface = new ClaimInterface(handle,usbDevice);
            result = LibUsb.claimInterface(handle, device.qtConfigIndex);

            if (result != LibUsb.SUCCESS) {
                logger.error("Could not get Quicktime Interface");
                throw new LibUsbException("Unable to claim interface.", result);
            }

            // Clear features on the bulk endpoints
//            clearFeature(usbDevice, handle, claimInterface.inboundBulkEndpointAddress, claimInterface.outboundBulkEndpointAddress);

            // Setup streams and start reading
            byte[] lengthBuffer = new byte[4];
            ByteBuffer buffer = ByteBuffer.wrap(lengthBuffer);

            while (stopSignal.isEmpty()) {
                IntBuffer transferred_buffer = BufferUtils.allocateIntBuffer();

                int transferred = LibUsb.bulkTransfer(handle, claimInterface.inboundBulkEndpointAddress, buffer, transferred_buffer,TIMEOUT);

                if (transferred < 0) {
                    logger.error("Failed reading 4 bytes length, only received: {}", transferred);
                    stopSignal.add(new Object()); // Signal to stop
                    break;
                }

                int length = buffer.getInt() - 4; // Subtract header length
                byte[] dataBuffer = new byte[length];

                transferred = LibUsb.bulkTransfer(handle, claimInterface.inboundBulkEndpointAddress, ByteBuffer.wrap(dataBuffer), transferred_buffer,1000);

                if (transferred < 0) {
                    logger.error("Failed reading payload, only received: {}/{} bytes", transferred, length);
                    stopSignal.add(new Object()); // Signal to stop
                    break;
                }

                if (dump && dumpInWriter != null) {
                    dumpInWriter.write(dataBuffer);
                }

                receiver.receiveData(dataBuffer);
            }

        } finally {
            LibUsb.close(handle);
            LibUsb.exit(context);
        }
    }

    private void clearFeature(UsbDevice usbDevice, DeviceHandle handle, byte inboundBulkEndpointAddress, byte outboundBulkEndpointAddress) throws Exception {
        // Clearing features on bulk endpoints
        // Using LibUSB commands for endpoint control

        int result = LibUsb.controlTransfer(handle,
                (byte) 0x02, // bmRequestType
                (byte) 0x01, // bRequest
                (short) 0x00, // wValue
                inboundBulkEndpointAddress, // wIndex
                null, // data buffer
                1000 // timeout
        );

        if (result < 0) {
            throw new LibUsbException("Clear feature failed for inbound", result);
        }

        result = LibUsb.controlTransfer(handle,
                (byte) 0x02, // bmRequestType
                (byte) 0x01, // bRequest
                (short) 0x00, // wValue
                outboundBulkEndpointAddress, // wIndex
                null, // data buffer
                1000 // timeout
        );

        if (result < 0) {
            throw new LibUsbException("Clear feature failed for outbound", result);
        }
    }
}
