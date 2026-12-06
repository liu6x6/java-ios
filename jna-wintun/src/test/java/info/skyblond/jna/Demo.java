package info.skyblond.jna;

import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.IPHlpAPI;
import com.sun.jna.platform.win32.WinBase;
import info.skyblond.jna.wintun.*;
import org.pcap4j.packet.*;
import org.pcap4j.packet.namednumber.IcmpV6Code;
import org.pcap4j.packet.namednumber.IcmpV6Type;
import org.pcap4j.packet.namednumber.IpNumber;
import org.pcap4j.packet.namednumber.IpVersion;

import java.io.EOFException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Random;

public class Demo {
//    private InetAddress ip;

//    public InetAddress getIp() throws UnknownHostException {
//        if (null == ip) {
//            return Inet6Address.getByName("0020::100");
//        }
//       return ip;
//    }

    static private void handlePacket(WintunSession session, byte[] packet) throws IllegalRawDataException, NativeException {
        boolean isV6 = (packet[0] & (byte) 0xf0) == (byte)0x60;

        System.out.println("Get IPv6 = " + isV6 + "\n packet from OS \n  Size: " + packet.length + " bytes");

        if (isV6) {
            IpV6Packet v6Packet = IpV6Packet.newPacket(packet, 0, packet.length);
            System.out.println(v6Packet);

           if (v6Packet.getPayload() instanceof IcmpV6CommonPacket) {
               IcmpV6CommonPacket icmpV6Common = (IcmpV6CommonPacket) v6Packet.getPayload();
               if (icmpV6Common.getPayload() instanceof IcmpV6EchoRequestPacket) {
                   IcmpV6EchoRequestPacket request = (IcmpV6EchoRequestPacket) icmpV6Common.getPayload();

                   IpV6Packet reply = new IpV6Packet.Builder()
                           .version(IpVersion.IPV6)
                           .trafficClass(IpV6SimpleTrafficClass.newInstance((byte) 0x00))
                           .flowLabel(IpV6SimpleFlowLabel.newInstance(0))
                           .srcAddr(v6Packet.getHeader().getDstAddr())
                           .dstAddr(v6Packet.getHeader().getSrcAddr())
                           .nextHeader(IpNumber.ICMPV6)
                           .hopLimit((byte) 127)
                           .correctLengthAtBuild(true)
                           .payloadBuilder(
                                   new IcmpV6CommonPacket.Builder()
                                           .srcAddr(v6Packet.getHeader().getDstAddr())
                                           .dstAddr(v6Packet.getHeader().getSrcAddr())
                                           .type(IcmpV6Type.ECHO_REPLY)
                                           .code(IcmpV6Code.NO_CODE)
                                           .correctChecksumAtBuild(true)
                                           .payloadBuilder(
                                                   new IcmpV6EchoReplyPacket.Builder()
                                                           .identifier(request.getHeader().getIdentifier())
                                                           .sequenceNumber(request.getHeader().getSequenceNumber())
                                                           .payloadBuilder(request.getPayload().getBuilder())
                                           )
                           )
                           .build();

                   System.out.println("Reply: \n$reply");
                   session.writePacket(reply.getRawData(),0,reply.getRawData().length);
               }
           }
        } else {
            IpV4Packet v4Packet = IpV4Packet.newPacket(packet, 0, packet.length);
            System.out.println("got a new iP4 packaet" + v4Packet);
        }
    }


    public static AdapterIPAddress getIpA(InetAddress ip6,byte prefixLength) throws UnknownHostException {
        return new AdapterIPAddress(
                ip6,
                prefixLength,
                0xFFFFFFFFL,
                0xFFFFFFFFL,
                -1);
    }

    public static void main(String[] args) throws Exception {

        System.out.println("Current wintun version: " + WintunLib.getINSTANCE().WintunGetRunningDriverVersion());

        String guidStr = Guid.GUID.newGuid().toGuidString();

        WintunAdapter adapter = new WintunAdapter("Wintun Adapter","wintun",guidStr);
        WintunSession session = adapter.newSession(0x800000);


        Thread t1 = new Thread(() -> {
            System.out.println("We are in thread 1");
            InetAddress ip = null;
            try {
                ip = Inet6Address.getByName("0020::100");
            } catch (UnknownHostException e) {
                System.err.println("Could not grenade new random IP ");
                throw new RuntimeException(e);
            }


            int count = 0;
            while (true) {
                try {
                    if (ip != null) {
                        adapter.dissociateIp(ip);
                    }
                } catch (Exception e) {
                    System.out.println("Can not dissociated Ip " + ip);
                    e.printStackTrace();
                }

                int random = new Random().nextInt(0, 195) + 5;

                try {
                    ip = Inet6Address.getByName("0020::"+random);
                } catch (UnknownHostException e) {
                    System.err.println("Could not grenate new random Ip ");
                    throw new RuntimeException(e);
                }
                System.out.println("Set new ip to: " + ip.toString());

                try {
                    adapter.associateIp(
                          getIpA( ip, (byte) 64)
                    );
                } catch (UnknownHostException e) {
                    System.out.println("Could not associate Ip " + ip);
                    e.printStackTrace();
                }
                adapter.setMTU(IPHlpAPI.AF_INET6,16000);

                try {
                    Thread.sleep(20* 1000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }

        });
        t1.start();

        Thread t2 = new Thread(() -> {
            System.out.println("read data! in thread 2");
            byte[] result;
            while (true) {

                try {
                    result = session.readPacket(WinBase.INFINITE);
                } catch (NativeException | EOFException e) {
                    System.err.println("Could not read Packed in Thread 2");
                    throw new RuntimeException(e);
                }

                if (result != null) {
                    System.out.println("result != null. result = " + Arrays.toString(result));
                    System.out.println(" will start new thread to and receive");
                    byte[] data = Arrays.copyOf(result,result.length);
                    Thread t3 = new Thread(() -> {
                        try {
                            handlePacket(session, data);
                        } catch (IllegalRawDataException | NativeException e) {
                            e.printStackTrace();
//                        throw new RuntimeException(e);
                            System.out.println("Failed handle the Packted");
                        }
                    });
                    t3.start();
                }
            }
        });

        t2.start();


        while (t2.isAlive()) {
            Thread.sleep(1 * 1000);
        }
        System.out.println("Closing all!");

        session.close();
        adapter.close();
    }



}
