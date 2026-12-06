package com.xiao.ios.lockdown.lockdownService.debug;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

    public  class DebugServerCommand {
        private static final Logger logger = LoggerFactory.getLogger(DebugServerCommand.class);
        private static final String HEX_CHARS = "0123456789ABCDEF";

        private static final String COMMAND_Q_SET_LOGGING = "QSetLogging:bitmask=LOG_ALL|LOG_RNB_REMOTE|LOG_RNB_PACKETS;";
        private static final String COMMAND_Q_SET_PacketSize = "QSetMaxPacketSize:";
        private static final String COMMAND_Q_SET_WorkingDir = "QSetWorkingDir:";

        private static final String COMMAND_Q_LaunchSuccess = "qLaunchSuccess";



        private static final String prifx = "$";
        public String name;
        public List<String> argv;

        public DebugServerCommand(String name, List<String> argv) {
            this.name = name;
            this.argv = argv;
        }

        public static String getCommandQ_Setlogging() {
            DebugServerCommand client = new DebugServerCommand(COMMAND_Q_SET_LOGGING,null);
            return client.formatCommand(null,true);
        }

        public static String getCOMMANDQ_SET_PacketSize() {
            var argument = "1024";
            var argv = List.of(
                    argument
            );
            DebugServerCommand client = new DebugServerCommand(COMMAND_Q_SET_PacketSize,argv);
            return client.formatCommand("1024",true);
        }

        public static String getCOMMANDQ_SET_WorkingDir(String argument) {
            var argv = List.of(
                    argument
            );
            DebugServerCommand client = new DebugServerCommand(COMMAND_Q_SET_WorkingDir,argv);
            return client.formatCommand(argument,true);
        }

        public static String getCOMMAND_V_RUN(String argument) {
            var argv = List.of(
                    argument
            );
            DebugServerCommand client = new DebugServerCommand("vRun;",argv);
            return client.formatCommand(argument,true);
        }

        public static String getCommandC() {
            String cmd1 = "c";
            List<String> argv = List.of();
            DebugServerCommand client = new DebugServerCommand(cmd1,argv);
            return client.formatCommand(true);
        }

        public static String getCOMMANDQ_LaunchSuccess() {
            List<String> argv = List.of();

            DebugServerCommand client = new DebugServerCommand(COMMAND_Q_LaunchSuccess,argv);
            return client.formatCommand(true);
        }

        public static String getCommandA(String argument) throws DebugServerException {
            var argv = List.of(argument);

            DebugServerCommand client = new DebugServerCommand("A",argv);
            var cmdA_aftercoded = client.setArgv(argv);
            logger.debug("A command: {}",cmdA_aftercoded);
            return cmdA_aftercoded;
        }

        public static String getCommandHC() {
            String cmd1 = "Hc0";
            List<String> argv = List.of();
            DebugServerCommand client = new DebugServerCommand(cmd1,argv);
            return client.formatCommand(true);
        }

        public static String getCommand3() {
            String cmd1 = "\u0003";
            List<String> argv = List.of();

            DebugServerCommand client = new DebugServerCommand(cmd1,argv);

            return client.formatCommand(true);
        }

        public static String getCommandK() {
            String cmd1 = "k";
            List<String> argv = List.of();

            DebugServerCommand client = new DebugServerCommand(cmd1,argv);
            return client.formatCommand(true);
        }

        public static String getCommandD() {
            String cmd = "D";
            List<String> argv = List.of();
            DebugServerCommand debugServerCommand = new DebugServerCommand(cmd,argv);
            return debugServerCommand.formatCommand(true);
        }

        public String formatCommand(String arguments, boolean calculateChecksum) {
            String encodedArgs = argv != null ? hexEncode(arguments) : "";
            String fullCommand = name + encodedArgs;

            String checksumHash = "#00";
            if (calculateChecksum) {
                int checksum = calculateChecksum(fullCommand);
                checksumHash = String.format("#%02X", checksum & 0xFF);
            }

            String formatted = prifx + fullCommand + checksumHash;
            logger.info("Formatted command: {} size: {} checksum: {}", formatted, formatted.length(), checksumHash);

            return formatted;
        }

        public String formatCommand(boolean calculateChecksum) {

            StringBuilder arguments = new StringBuilder();
            for (int i = 0; i < this.argv.size(); i++) {
                logger.info("argv[{}]: {}", i, argv.get(i));
                arguments.append(argv.get(i));
            }

            String encodedArgs = hexEncode(arguments.toString());
            String fullCommand = name + encodedArgs;

            String checksumHash = "#00";
            if (calculateChecksum) {
                int checksum = calculateChecksum(fullCommand);
                checksumHash = String.format("#%02X", checksum & 0xFF);
            }

            String formatted = prifx + fullCommand + checksumHash;
            logger.info("Formatted command: {} size: {} checksum: {}", formatted, formatted.length(), checksumHash);

            return formatted;
        }


        // Helper methods
        private String hexEncode(String input) {
            if (input.isEmpty()) {
                return "";
            }
            StringBuilder encoded = new StringBuilder(input.length() * 2);
            for (char c : input.toCharArray()) {
                encoded.append(HEX_CHARS.charAt((c >> 4) & 0xF));
                encoded.append(HEX_CHARS.charAt(c & 0xF));
            }
            return encoded.toString();
        }

        private int calculateChecksum(String input) {
            int checksum = 0;
            for (char c : input.toCharArray()) {
                checksum += c;
            }
            return checksum;
        }


        public String setEnvironmentHexEncoded(String argument) throws DebugServerException {
            if (argument == null) {
                throw new DebugServerException("Invalid environment variable");
            }

            StringBuilder packet = new StringBuilder("A");
            int i = 0;
            String hexArg = hexEncode(argument);
            packet.append(String.format(",%d,%d,%s", hexArg.length(), i, hexArg));


            DebugServerCommand command = new DebugServerCommand("",null);

            return command.formatCommand(true);
        }

        public String setArgv(List<String> argv) throws DebugServerException {
            if (argv == null || argv.isEmpty()) {
                logger.error("A command need path");
                throw new DebugServerException("Invalid arguments");
            }

            StringBuilder packet = new StringBuilder("A");

            for (int i = 0; i < argv.size(); i++) {
                String arg = argv.get(i);
                String hexArg = hexEncode(arg);//toHex(arg);
                packet.append(hexArg.length()).append(",").append(i).append(",").append(hexArg);

            }

            DebugServerCommand command = new DebugServerCommand(packet.toString(), new ArrayList<>());
            return command.formatCommand(true);
        }

        private static String toHex(String str) {
            StringBuilder hexBuilder = new StringBuilder();
            for (char c : str.toCharArray()) {
                hexBuilder.append(String.format("%02x", (int) c)); // 每个字符转换为 2 位十六进制
            }
            return hexBuilder.toString();
        }

    }