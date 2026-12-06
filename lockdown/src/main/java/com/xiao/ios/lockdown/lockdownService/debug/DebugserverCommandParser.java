package com.xiao.ios.lockdown.lockdownService.debug;


public class DebugserverCommandParser {

    private static final int CHECKSUM_LENGTH = 2; // 校验和固定为2位

    public static ParsedCommand unformatCommand(String formattedCommand) {
        if (formattedCommand == null || formattedCommand.length() < (CHECKSUM_LENGTH + 2)) {
            throw new IllegalArgumentException("Invalid formatted command");
        }

        if (!formattedCommand.startsWith("$") || !formattedCommand.contains("#")) {
            throw new IllegalArgumentException("Malformed formatted command");
        }

        // 找到 `#` 号的位置
        int checksumIndex = formattedCommand.lastIndexOf('#');
        if (checksumIndex < 2 || checksumIndex + CHECKSUM_LENGTH >= formattedCommand.length()) {
            throw new IllegalArgumentException("Invalid checksum format");
        }

        // 提取 "$" 和 "#" 之间的内容
        String rawCommand = formattedCommand.substring(1, checksumIndex);

        // 解析 `A` 命令
        if (rawCommand.startsWith("A")) {
            return parseACommand(rawCommand);
        }

        // 解析普通 `command:parameter` 格式
        return parseNormalCommand(rawCommand);
    }

    /**
     * 解析 `A<length>,<index>,<hex_data>` 结构
     */
    private static ParsedCommand parseACommand(String rawCommand) {
        String[] parts = rawCommand.substring(1).split(",", 3); // 跳过 "A"，然后分割

        if (parts.length < 3) {
            throw new IllegalArgumentException("Malformed A command");
        }

        int length = Integer.parseInt(parts[0], 10); // 长度
        int index = Integer.parseInt(parts[1], 10); // 参数索引
        String hexData = parts[2];

        if (hexData.length()  != length) {
            throw new IllegalArgumentException("Hex data length mismatch");
        }

        String asciiData = hexToAscii(hexData);
        return new ParsedCommand("A", asciiData, index);
    }

    /**
     * 解析 `command:hex_parameter` 结构
     */
    private static ParsedCommand parseNormalCommand(String rawCommand) {
        String command;
        String parameter = null;
        int paramIndex = rawCommand.indexOf(':');

        if (paramIndex != -1) {
            command = rawCommand.substring(0, paramIndex);
            parameter = rawCommand.substring(paramIndex + 1);
            parameter = hexToAscii(parameter);
        } else {
            command = rawCommand;
        }

        return new ParsedCommand(command, parameter);
    }

    /**
     * 将十六进制字符串转换为 ASCII
     */
    public static String hexToAscii(String hex) {
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < hex.length(); i += 2) {
            String hexChar = hex.substring(i, i + 2);
            int charCode = Integer.parseInt(hexChar, 16);
            output.append((char) charCode);
        }
        return output.toString();
    }

    /**
     * 解析结果存储类
     */
    public static class ParsedCommand {
        public final String command;
        public final String parameter;
        public final Integer index; // `A` 命令的参数索引

        public ParsedCommand(String command, String parameter) {
            this.command = command;
            this.parameter = parameter;
            this.index = null;
        }

        public ParsedCommand(String command, String parameter, int index) {
            this.command = command;
            this.parameter = parameter;
            this.index = index;
        }

        @Override
        public String toString() {
            if ("A".equals(command)) {
                return "Command: A, Index: " + index + ", Parameter: " + parameter;
            }
            return "Command: " + command + ", Parameter: " + (parameter != null ? parameter : "null");
        }
    }

}

