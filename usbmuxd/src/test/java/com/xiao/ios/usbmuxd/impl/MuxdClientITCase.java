//package com.xiao.ios.usbmuxd.impl;
//
//import com.xiao.ios.usbmuxd.MuxdClient;
//import com.xiao.ios.usbmuxd.MuxdConfig;
//import com.xiao.ios.usbmuxd.MuxdDeviceInfos;
//import com.xiao.ios.usbmuxd.exception.PairRecordException;
//import com.xiao.ios.usbmuxd.muxdMessage.PairRecord;
//import com.xiao.ios.usbmuxd.server.FakeUsbMuxdServer;
//import com.xiao.ios.usbmuxd.server.Fixtures.FixturesUtil;
//import org.testng.Assert;
//import org.testng.annotations.BeforeMethod;
//import org.testng.annotations.Test;
//
//import java.io.IOException;
//import java.util.List;
//
//public class MuxdClientITCase {
//
//    private MuxdClient muxdClient;
//
//    @BeforeMethod
//    public void setUp() {
//        muxdClient = new MuxdClient();
//    }
//
//    @Test
//    public void testListDevice() {
//        List<MuxdDeviceInfos> devices = muxdClient.listDevice();
//
//        if (!devices.isEmpty()) {
//            MuxdDeviceInfos device = devices.get(0);
//            Assert.assertNotNull(device.getUDID());
//        }
//        Assert.assertNotNull(devices);
//    }
//
//    @Test
//    public void testListDevice2() throws IOException {
//        try {
//            String usbMuxd = "/Users/xl/Desktop/usbmuxd";
//            FakeUsbMuxdServer server = new FakeUsbMuxdServer(usbMuxd);
//            server.setType(FixturesUtil.FixturesType.DEVICE_LIST);
//            server.start();
//
//            MuxdConfig.setHost("127.0.0.1");
//            MuxdConfig.setPort(27016);
//            MuxdConfig.setSocketPath(usbMuxd);
//
//            MuxdClient muxdClient = new MuxdClient();
//            Assert.assertNotNull(muxdClient);
//
//            List<MuxdDeviceInfos> devices = muxdClient.listDevice();
//            if (!devices.isEmpty()) {
//                MuxdDeviceInfos device = devices.get(0);
//                Assert.assertNotNull(device.getUDID());
//            }
//            Assert.assertEquals(devices.size(), 1);
//            Assert.assertEquals(devices.get(0).getUDID(), "63c3d055c4f83e960e5980fa68be0fbf7d4ba74c");
//            Assert.assertNotNull(devices);
//
//            server.stop();
//        } finally {
//            MuxdConfig.reset();
//        }
//    }
//
//    @Test
//    public void testListDevice3() throws IOException {
//        try {
//            String usbMuxd = "/Users/xl/Desktop/usbmuxd";
//            FakeUsbMuxdServer server = new FakeUsbMuxdServer(usbMuxd);
//            server.setType(FixturesUtil.FixturesType.DEVICE_LIST2);
//            server.start();
//
//            MuxdConfig.setHost("127.0.0.1");
//            MuxdConfig.setPort(27016);
//            MuxdConfig.setSocketPath(usbMuxd);
//
//            MuxdClient muxdClient1 = new MuxdClient();
//            Assert.assertNotNull(muxdClient1);
//
//            List<MuxdDeviceInfos> devices = muxdClient1.listDevice();
//            if (!devices.isEmpty()) {
//                MuxdDeviceInfos device = devices.get(0);
//                Assert.assertNotNull(device.getUDID());
//            } else {
//                System.out.println("There is no device no need test");
//                return;
//            }
//            Assert.assertEquals(devices.size(), 2);
//            Assert.assertNotNull(devices);
//
//            server.stop();
//        }
//        finally {
//            MuxdConfig.reset();
//        }
//    }
//
//    @Test
//    public void testReadBuid() {
//        List<MuxdDeviceInfos> devices = muxdClient.listDevice();
//        if (devices.isEmpty()) {
//            System.out.println("there is no device no need test");
//            return;
//        };
//        String buid = muxdClient.readBuid();
//        System.out.println("BUID = " + buid);
//        Assert.assertNotNull(buid);
//    }
//
//    @Test
//    public void testReadPairRecord() throws PairRecordException {
//        List<MuxdDeviceInfos> devices = muxdClient.listDevice();
//        if (devices.isEmpty()) {
//            System.out.println("there is no device no need test");
//            return;
//        }
//        MuxdDeviceInfos device = devices.get(0);
//
//        PairRecord pairRecord = muxdClient.readPairRecordData(device);
//        Assert.assertNotNull(pairRecord);
//    }
//}
