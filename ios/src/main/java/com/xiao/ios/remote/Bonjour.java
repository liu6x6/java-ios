package com.xiao.ios.remote;

import org.apache.commons.lang.SystemUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class Bonjour {

    private Bonjour() {}

    private static final Logger logger = LoggerFactory.getLogger("device");
    protected static List<String> remotedAddresses = new ArrayList<>();

    public static List<String> getRemotedAddresses(String targetInterface) throws IOException {
        Map<String, Enumeration<InetAddress>> adapters = getAdapters(targetInterface);
        if(!targetInterface.isEmpty()) {
            //check if Bonjour can find targetInterface
            if (adapters.containsKey(targetInterface)) {
                logger.info("Bonjour find target interface: {}", targetInterface);
            } else {
                throw new IOException(String.format("Bonjour can't find target interface: %s", targetInterface));
            }
        }
        Map<String, InetAddress> addresses = getIPv6Addresses(adapters);
        logger.info("{} Totally {} IPv6 addresses found. {}", targetInterface, addresses.size(), addresses);
        if (SystemUtils.IS_OS_MAC) {
            return calculateRemotedAddresses(addresses);
        }
        Map<String, BonjourQuery> bonjourQueries = getBonjourQueries(addresses);
        remotedAddresses = new ArrayList<>();
        bonjourQueries.forEach((address, bonjourQuery) -> {
            String niceName = address.split("%")[1];
            try {
                TimeUnit.SECONDS.sleep(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            bonjourQuery.serviceBrowser.start();
            String remoteAddress = bonjourQuery.remotedListener.getAddress();
            if (remoteAddress != null) {
                remotedAddresses.add(remoteAddress + "%" + niceName);
            }
        });
        return remotedAddresses;
    }

    public static List<String> calculateRemotedAddresses(Map<String, InetAddress> addresses) {
        List<String> results = new ArrayList<>();
        for (InetAddress address : addresses.values()) {
            String ip = address.getHostAddress();
            int index = ip.lastIndexOf("%");
            if (index >= 2) {
                String key = ip.substring(index - 2, index);
                String converted = Integer.toHexString(255 - Integer.parseInt(key, 16)).toLowerCase();
                results.add(ip.substring(0, index - 2) + converted + ip.substring(index));
            }
        }
        return results;
    }

    public static Map<String, BonjourQuery> getBonjourQueries(Map<String, InetAddress> addresses) {
        Map<String, BonjourQuery> bonjourQueries = new HashMap<>();
        addresses.forEach((name, inetAddress) -> {
            BonjourQuery bonjourQuery = new BonjourQuery(name, inetAddress);
            bonjourQueries.put(name, bonjourQuery);
        });
        return bonjourQueries;
    }


    private static boolean isIOSNetworkInterface(NetworkInterface networkInterface) throws SocketException {
        if (SystemUtils.IS_OS_MAC && networkInterface.isUp()) {
            return isIOSNetAdapterMac(networkInterface);
        }
        if (SystemUtils.IS_OS_LINUX && networkInterface.isUp()) {
            return isIOSNetAdapterLinux(networkInterface);
        }
        if (SystemUtils.IS_OS_WINDOWS) {
            return isIOSNetAdapterWin(networkInterface);
        }
        return false;
    }

    private static boolean isIOSNetAdapterLinux(NetworkInterface networkInterface) {
        return networkInterface.getName().startsWith("OT-DL");
    }

    private static boolean isIOSNetAdapterMac(NetworkInterface networkInterface) {
        return networkInterface.getName().startsWith("en");
    }
    private static boolean isIOSNetAdapterWin(NetworkInterface networkInterface) throws SocketException {

        var name = networkInterface.getName();
        var displayName = networkInterface.getDisplayName();
        var address = networkInterface.getInterfaceAddresses().toString();
        if (displayName.contains("UsbNcm") && displayName.contains("WeTest")) {
            logger.info("Found one adapter name = {} displayName = {} up = {} address = {}", name, displayName, networkInterface.isUp(), address);
            return true;
        }
        return false;
    }

    public static Map<String, Enumeration<InetAddress>> getAdapters(String targetInterface) throws SocketException {
        Map<String, Enumeration<InetAddress>> adapters = new HashMap<>();
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces.hasMoreElements()) {
            NetworkInterface networkInterface = interfaces.nextElement();
            if(targetInterface.isEmpty()) {
                if (isIOSNetworkInterface(networkInterface)) {
                    adapters.put(networkInterface.getName(), networkInterface.getInetAddresses());
                }
            } else {
                if (networkInterface.isUp() && networkInterface.getName().equals(targetInterface)) {
                    adapters.put(networkInterface.getName(), networkInterface.getInetAddresses());
                    break;
                }
            }
        }
        return adapters;
    }

    public static Map<String, InetAddress> getIPv6Addresses(Map<String, Enumeration<InetAddress>> adapters) {
        Map<String, InetAddress> addresses = new HashMap<>();
        adapters.forEach((name, networkInterface) -> {
            InetAddress inetAddress = networkInterface.nextElement();
            if (inetAddress instanceof Inet6Address && (SystemUtils.IS_OS_LINUX
                    || (SystemUtils.IS_OS_MAC && !networkInterface.hasMoreElements()) || (SystemUtils.IS_OS_WINDOWS && !networkInterface.hasMoreElements()))) {
                addresses.put(inetAddress.getHostAddress(), inetAddress);
            }
        });
        return addresses;
    }
}
