//package com.xiao.ios.usbmuxd.server;
//
//import com.xiao.ios.usbmuxd.server.Fixtures.FixturesUtil;
//import org.apache.commons.lang.SystemUtils;
//import org.newsclub.net.unix.AFUNIXServerSocket;
//import org.newsclub.net.unix.AFUNIXSocketAddress;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//
//import java.io.*;
//import java.net.ServerSocket;
//import java.net.Socket;
//
//public class FakeUsbMuxdServer {
//
//    private String usbmuxd;
//    private int port;
//    private ServerSocket server;
//    private boolean isRunning = false;
//
//    private static final Logger logger = LoggerFactory.getLogger("FakeUsbMuxdServer");
//
//    public FakeUsbMuxdServer(String usbmuxd, int port, FixturesUtil.FixturesType type) throws IOException {
//        this.usbmuxd = usbmuxd;
//        this.port = port;
//        this.type = type;
//        FixturesUtil.initFixtures();
//    }
//
//    public FakeUsbMuxdServer(String usbmuxd) throws IOException {
//        this.usbmuxd = usbmuxd;
//        FixturesUtil.initFixtures();
//    }
//
//    public FakeUsbMuxdServer(int port) {
//        this.port = port;
//    }
//
//    private FixturesUtil.FixturesType type;
//
//    private byte[] getFixtureData() {
//        return FixturesUtil.fixtureContents.get(this.type);
//    }
//
//    public void setType(FixturesUtil.FixturesType type) {
//        this.type = type;
//    }
//
//    public void setFixturesType(FixturesUtil.FixturesType type) {
//        this.type = type;
//    }
//
//    public void createServer() throws IOException {
//
//        if (SystemUtils.IS_OS_WINDOWS) {
//            server = new ServerSocket(port);
//            logger.info("create server at port: ",port);
//        } else {
//            File socketFile = new File(usbmuxd);
//            server = AFUNIXServerSocket.newInstance();
//            server.bind(new AFUNIXSocketAddress(socketFile));
//            logger.info("start the fakeUsbMuxd at:", usbmuxd);
//        }
//
//    }
//
//    public void stop() throws IOException {
//        server.close();
//        isRunning = false;
////        server = null;
//    }
//
//    public void start() throws IOException {
//
//        createServer();
//        isRunning = true;
//        new Thread(new  Runnable() {
//            @Override
//            public void run() {
//                while (isRunning && !Thread.interrupted()) {
//                    logger.info("Waiting for connection...");
//
//                    try (Socket sock = server.accept()) {
//                        logger.info("Connected: " + sock);
//
//                        try (InputStream is = sock.getInputStream(); //
//                             OutputStream os = sock.getOutputStream()) {
//
//                            byte[] buf = new byte[1024];
//                            int read = is.read(buf);
//                            logger.info("Client's request: " + new String(buf, 0, read, "UTF-8"));
//
//
//                            logger.info("going to wirite message type = {}",type);
//                            os.write(getFixtureData());
//                            os.flush();
//
////                    logger.info("Saying hello to client " + os);
////                    os.write("Hello, dear Client".getBytes("UTF-8"));
////                    os.flush();
//
////
////                    logger.info("Now counting to 5...");
////                    DataOutputStream dout = new DataOutputStream(os);
////                    DataInputStream din = new DataInputStream(is);
////                    int number = 0;
////                    while (!Thread.interrupted()) {
////                        number++;
////                        logger.info("write " + number);
////                        dout.writeInt(number);
////                        try {
////                            Thread.sleep(1000);
////                        } catch (InterruptedException e) {
////                            e.printStackTrace();
////                            break;
////                        }
////                        if (number > 10) {
////                            logger.info("write -123 (end of numbers)");
////                            dout.writeInt(-123); // in this demo, -123 is our magic number to indicate the end
////                            break;
////                        }
////
////                        // verify the number from the client
////                        // in the demo, the client just sends 2 * our number
////                        int theirNumber = din.readInt();
////                        logger.info("received " + theirNumber);
////                        if (theirNumber != (number * 2)) {
////                            throw new IllegalStateException("Received the wrong number: " + theirNumber);
////                        }
////                    }
//                        }
//                    } catch (IOException e) {
////                        if (server.isClosed()) {
////                            throw e;
////                        } else {
//                            logger.error(String.valueOf(e));
////                        }
//                    }
//                }
//            }
//        }).start();
//
//    }
//
//    public static void main(String[] args) throws IOException {
//
//        String usbMuxd = "/Users/xl/Desktop/usbmuxd";
//        FakeUsbMuxdServer server = new FakeUsbMuxdServer(usbMuxd);
//        server.type = FixturesUtil.FixturesType.DEVICE_LIST;
//        server.start();
//
//    }
//
//
//
//}
