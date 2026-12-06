package com.xiao.ios17.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.commons.lang.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RemotedHandler {

    private RemotedHandler() {}

    private static final Logger logger = LoggerFactory.getLogger("device");
    private static final Object lock = new Object();

    public static int getRemotedPid() throws IOException {
        int pid = 0;
        String grepString = "/usr/libexec/remoted";
        Process process = new ProcessBuilder("ps", "aux").start();
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        List<String> processList = new ArrayList<>();
        String line;
        while ((line = bufferedReader.readLine()) != null) {
            processList.add(line);
        }
        Optional<String> optionalResult = processList.stream().filter(r -> StringUtils.containsIgnoreCase(r, grepString)).findFirst();
        if (optionalResult.isPresent()) {
            String[] parts = optionalResult.get().trim().split("\\s+");
            if (parts.length > 1) {
                pid = Integer.parseInt(parts[1]);
            }
        }
        return pid;
    }


    public static String stopRemotedIfRequired() throws IOException {
        synchronized (lock) {
            int pid = getRemotedPid();
            String command = "sudo kill -STOP " + pid;
            if (pid != 0) {
                logger.info("Executing command: sudo kill -STOP pid:{}", pid);
                new ProcessBuilder("sudo", "kill", "-STOP", String.valueOf(pid)).start();
            }
            return command;
        }
    }

    public static String contRemotedIfRequired() throws IOException {
        synchronized (lock) {
            int pid = getRemotedPid();
            String command = "sudo kill -CONT " + pid;
            if (pid != 0) {
                logger.info("Executing command: sudo kill -CONT pid:{}", pid);
                new ProcessBuilder("sudo", "kill", "-CONT", String.valueOf(pid)).start();
            }
            return command;
        }
    }
}
