package com.xiao.ios17.server;

import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.IPHlpAPI;
import com.sun.jna.platform.win32.WinBase;
import info.skyblond.jna.wintun.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class WinTunDevice {
   private final int tunId;
   private int mtu;
   private String name;
   private WintunAdapter adapter;
   private WintunSession session;
   private String address;
   private static final int TUN_DEVICE_SERVICE_MTU = 16000;
   private boolean closed = false;

   private static final Logger logger = LoggerFactory.getLogger(WinTunDevice.class);

   public WinTunDevice(int tunId, String name) {
      this.tunId = tunId;
      this.name = name;
      init();
   }

   // init the wintun device
   private void init() {
      String guidStr = Guid.GUID.newGuid().toGuidString();
      adapter = new WintunAdapter("Wintun Adapter " + this.tunId,"wintun", guidStr);
      session = adapter.newSession(0x800000);
   }

   public void setReadMtu(int mtu) {
      this.mtu = mtu;
   }

   public void setAddress(String address) {
      this.address = address;
   }

   public static AdapterIPAddress getIp6(InetAddress ip6, byte prefixLength) {
      return new AdapterIPAddress(
              ip6,
              prefixLength,
              0xFFFFFFFFL,
              0xFFFFFFFFL,
              -1);
   }

   // set mtu
   public void config() {
      InetAddress ip = null;
      try {
         ip = InetAddress.getByName(address);
      } catch (UnknownHostException e) {
         logger.error("Could not generate new random Ip = {}, mtu = {}", address, this.mtu, e);
      }
      adapter.associateIp(getIp6(ip, (byte) 64));
      adapter.setMTU(IPHlpAPI.AF_INET6, TUN_DEVICE_SERVICE_MTU);
   }

   public void setName(String name) {
       this.name = name;
   }

   public String getName() {
      return name;
   }

   public void write(byte[] data) {
      try {
         session.writePacket(data, 0, data.length);
      } catch (NativeException e) {
         logger.error("Could not write Packet.");
      }
   }

   public byte[] read() {
      byte[] result = new byte[0];
      try {
         while (true) {
            result = session.readPacket(WinBase.INFINITE);
            if (result == null || (Byte.toUnsignedInt(result[0]) >> 4 != 6)) {
               continue;
            }
            return result;
         }
      } catch (NativeException | IOException e) {
         logger.error("Could not read Packet.");
         return new byte[0];
      }
   }

   public void close() {
      if (!this.closed) {
         this.closed = true;
         try {
            session.close();
            adapter.close();
         } catch (Exception e) { // ignore
         }
      }
   }
}
