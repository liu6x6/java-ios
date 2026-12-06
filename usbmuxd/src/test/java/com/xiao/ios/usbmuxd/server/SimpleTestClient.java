package com.xiao.ios.usbmuxd.server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.SocketException;

import org.newsclub.net.unix.AFUNIXSocket;
import org.newsclub.net.unix.AFUNIXSocketAddress;


public class SimpleTestClient {
    public static void main(String[] args) throws IOException {

        String usbMuxd = "/Users/xl/Desktop/usbmuxd";

        final File socketFile = new File(usbMuxd);

        try (AFUNIXSocket sock = AFUNIXSocket.newInstance()) {
            try {
                sock.connect(new AFUNIXSocketAddress(socketFile));
            } catch (SocketException e) {
                System.out.println("Cannot connect to server. Have you started it?");
                System.out.println();
                throw e;
            }
            System.out.println("Connected");

            try (InputStream is = sock.getInputStream(); //
                 OutputStream os = sock.getOutputStream();) {

                byte[] buf = new byte[128];

                int read = is.read(buf);
                System.out.println("Server says: " + new String(buf, 0, read, "UTF-8"));

                System.out.println("Replying to server...");
                os.write("Hello Server".getBytes("UTF-8"));
                os.flush();

                System.out.println("Now reading numbers from the server...");
                DataInputStream din = new DataInputStream(is);
                DataOutputStream dout = new DataOutputStream(os);
                while (!Thread.interrupted()) {
                    int number = din.readInt();
                    if (number == -123) {
                        // by convention of this demo, if the number is -123, we stop.
                        // If we don't do this, we'll get an EOFException upon the next unsuccessful read.
                        break;
                    }
                    System.out.println(number);

                    int ourNumber = number * 2;

                    System.out.println("Sending back " + ourNumber);
                    dout.writeInt(ourNumber);
                }
            }
        }

        System.out.println("End of communication.");
    }
}
