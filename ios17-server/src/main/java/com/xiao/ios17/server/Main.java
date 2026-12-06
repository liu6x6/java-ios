package com.xiao.ios17.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {

    private static final URL JAR_PATH = Main.class.getProtectionDomain().getCodeSource().getLocation();
    static {
        try {
            Path TUN_PATH = Paths.get(JAR_PATH.toURI()).getParent();
            Path XML_PATH = TUN_PATH.resolve("logback.xml");

            System.out.println("JAR_PATH = " + JAR_PATH);
            System.out.println("XML_PATH = " + XML_PATH);
            System.setProperty("logback.configurationFile", XML_PATH.toString());
            System.setProperty("DL_HOME", TUN_PATH.toString());
        } catch (Exception ignored) {
        }

    }
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try {
            TunDeviceServerSocket serverSocket = new TunDeviceServerSocket();
            serverSocket.start();
        } catch (Exception e) {
            logger.error("Exception caught!", e);
        }
    }
}