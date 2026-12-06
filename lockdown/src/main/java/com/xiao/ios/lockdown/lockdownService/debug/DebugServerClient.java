package com.xiao.ios.lockdown.lockdownService.debug;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;


public class DebugServerClient implements Closeable {

    private static final Logger logger = LoggerFactory.getLogger(DebugServerClient.class);
    private static final int CHECKSUM_HASH_LENGTH = 2;


    private InputStream inputStream;
    private OutputStream outputStream;

    private String workingDir;
    private String appPath;

    private boolean noAckMode = false;


    public DebugServerClient(InputStream inputStream,OutputStream outputStream) {
        this.inputStream = inputStream;
        this.outputStream = outputStream;
    }

    public void setAppPath(String appPath) {
        this.appPath = appPath;
    }

    public void setWorkingDir(String workingDir) {
        this.workingDir = workingDir;
    }


    // after we got the in/out stream we could send message
    public void sendCommandsFlow() throws IOException, com.xiao.ios.lockdown.lockdownService.debug.DebugServerException {
        // 1. QSetLogging

        var cmdQ = DebugServerCommand.getCommandQ_Setlogging();
        sendCommand(cmdQ);

        var cmd_setSize = DebugServerCommand.getCOMMANDQ_SET_PacketSize();
        sendCommand( cmd_setSize);

        String workingDir = this.workingDir;
        var cmd_setWorkingDir = DebugServerCommand.getCOMMANDQ_SET_WorkingDir(workingDir);
        sendCommand(cmd_setWorkingDir);

        var path = this.appPath;
        var cmdA = DebugServerCommand.getCommandA(path);
        sendCommand( cmdA);

        var cmd_qLaunch = DebugServerCommand.getCOMMANDQ_LaunchSuccess();
        sendCommand( cmd_qLaunch);

        // hc
        var cmdHc0 = DebugServerCommand.getCommandHC();
        sendCommand( cmdHc0);

        // c
        var cmdC= DebugServerCommand.getCommandC();
        sendCommand( cmdC);

        var cmd3 = DebugServerCommand.getCommand3();
        sendCommand( cmd3);

    }

    public void sendCommandsFlow17() throws IOException, com.xiao.ios.lockdown.lockdownService.debug.DebugServerException {

        var cmdQ = DebugServerCommand.getCommandQ_Setlogging();
        sendCommand(cmdQ);

        var cmd_setSize = DebugServerCommand.getCOMMANDQ_SET_PacketSize();
        sendCommand( cmd_setSize);

        // for iOS17 it's vcommand
        String workingDir = this.workingDir;
        var cmdv = DebugServerCommand.getCOMMAND_V_RUN(workingDir);
        sendCommand(cmdv);

//        var path = this.appPath;
        var cmdA = DebugServerCommand.getCommandA(workingDir);
        sendCommand(cmdA);

        var cmd_qLaunch = DebugServerCommand.getCOMMANDQ_LaunchSuccess();
        sendCommand(cmd_qLaunch);

        // hc
        var cmdHc0 = DebugServerCommand.getCommandHC();
        sendCommand(cmdHc0);

        // c
        var cmdC= DebugServerCommand.getCommandC();
        sendCommand(cmdC);

        var cmd3 = DebugServerCommand.getCommand3();
        sendCommand(cmd3);

    }

    public void killProcess() throws IOException {
        // kill the app
        var cmdk = DebugServerCommand.getCommandK();
        sendCommand(cmdk);
        close();
    }

    private void sendCommand(String cmd) throws IOException {
        var cmdQ_data = cmd.getBytes(StandardCharsets.UTF_8);
        outputStream.write(cmdQ_data);
        outputStream.flush();
        // need handle the receive case
        var resp = receiveResponse();

        logger.info("got response = {}",resp);

    }

    private void sendAck() throws IOException {
        outputStream.write('+');
        outputStream.flush();
        logger.info("ACK sent");
    }

    /**
     * 发送 NACK (通常为"-") 给 debugserver，表示响应无效
     */
    private void sendNoAck() throws IOException {
        outputStream.write('-');
        outputStream.flush();
        logger.error("NACK sent");
    }

    private char receiveInternalChar() throws IOException {
        int ch = inputStream.read();
        if (ch == -1) {
            throw new IOException("No more data from debugserver.");
        }
        return (char) ch;
    }

    private String receiveFromSocket() throws IOException {
        InputStream in = inputStream;

        byte[] buffer = new byte[4096];
        int bytesRead = in.read(buffer);
        if (bytesRead < 0) {
            throw new IOException("No response from debugserver");
        }
        return new String(buffer, 0, bytesRead, StandardCharsets.UTF_8).trim();
    }

    public void keepReceiving() throws IOException {

        while (true) {
            String response = receiveResponse();
            logger.info("receive response {}",response);
            if (response.equalsIgnoreCase("OK") ||
                response.equalsIgnoreCase("+")){
                logger.info("receive OK");
            } else {
                logger.error("failed to get response");
                break;
            }
        }
    }


    private String receiveResponse() throws IOException {
        // Simplified version - actual implementation would need to:
        // 1. Handle ACK/NoACK mode
        // 2. Read prefix ($)
        // 3. Read until checksum
        // 4. Validate checksum
        // 5. Send ACK if valid

        StringBuilder buffer = new StringBuilder(1024);
        boolean skipPrefix = false;

        if (!noAckMode) {
            logger.info("attempting to receive ACK (+)");
//            data = receiveFromSocket();
            char d = receiveInternalChar();
            if (d == '+') {
                logger.info("received ACK (+)");
            } else if (d == '$') {
                logger.info("received prefix ($) instead of ACK");
                // 收到 '$' 说明已经开始响应数据
                buffer.append('$');
                skipPrefix = true;
            } else {
                logger.error("Unrecognized response when expecting ACK: d = {}",d);
                throw new IOException("Unrecognized response when expecting ACK: " + d);
            }
        }

       logger.info("skip_prefix: {}", skipPrefix);
        if (!skipPrefix) {
            logger.info("attempting to receive prefix ($)");
//             data = receiveFromSocket();
            char d = receiveInternalChar();
            if (d == '$') {
               logger.info("received prefix ($)");
                buffer.append('$');
            } else {
                throw new IOException("Unrecognized response when looking for prefix: " + d);
            }
        }

        int checksumLength = 3;//CHECKSUM_HASH_LENGTH;
        boolean receivingChecksum = false;

       logger.info("attempting to read response until checksum");

        while (checksumLength > 0) {
//            data = receiveFromSocket();
            char d = receiveInternalChar();
            logger.info("=============d = {}",d);
            // 当遇到 '#' 时，开始进入校验和部分
            if (d == '#') {
                receivingChecksum = true;
            }
            if (receivingChecksum) {
                checksumLength--;
            }
            buffer.append(d);
        }

        String fullResponse = buffer.toString();
        logger.info("full received response: {}" , fullResponse);

        if (noAckMode || isResponseChecksumValid(fullResponse)) {
            // 组装响应字符串：剥去前导 '$' 与末尾的 '#' 及校验和
            // 响应正文长度 = fullResponse.length() - 1 (去掉 '$') - (CHECKSUM_HASH_LENGTH + 1) (去掉 '#'和校验和)
            int respBodyLength = fullResponse.length() - 1 - (CHECKSUM_HASH_LENGTH + 1);
            if (respBodyLength < 0) {
                throw new IOException("Response format error: response too short.");
            }
            String response = fullResponse.substring(1, 1 + respBodyLength);

            // 如果未启用 noAckMode，则发送 ACK 确认
            if (!noAckMode) {
                sendAck();
            }
            logger.info("validated response: {}", response);
            return response;
        } else {
            if (!noAckMode) {
                sendNoAck();
            }
            throw new IOException("Response checksum error.");
        }

//        return receiveFromSocket();
    }

    private boolean isResponseChecksumValid(String response) {
        return true;
        // 响应至少要有 '$'、'#' 和2个校验和字符
//        if (response.length() < (1 + 1 + CHECKSUM_HASH_LENGTH)) {
//            return false;
//        }
//        // 查找 '#' 的位置
//        int hashIndex = response.lastIndexOf('#');
//        if (hashIndex == -1 || hashIndex + CHECKSUM_HASH_LENGTH >= response.length()) {
//            return false;
//        }
//
//        String body = response.substring(1, hashIndex); // 去掉 '$'
//        String checksumStr = response.substring(hashIndex + 1, hashIndex + 1 + CHECKSUM_HASH_LENGTH);
//
//        int checksum = 0;
//        for (int i = 0; i < body.length(); i++) {
//            checksum += body.charAt(i);
//        }
//        checksum %= 256;
//
//        String computedChecksum = String.format("%02x", checksum);
//        boolean valid = computedChecksum.equalsIgnoreCase(checksumStr);
//        System.out.println("computed checksum: " + computedChecksum + ", received checksum: " + checksumStr + ", valid: " + valid);
//        return valid;
    }


    public void setAckMode(boolean enabled) {
        this.noAckMode = !enabled;
        logger.info("ACK mode: {}", enabled);
    }

    // Exception class
    public static class DebugServerException extends Exception {
        public DebugServerException(String message) {
            super(message);
        }
    }



    public void close() throws IOException {
        // clean the resource
        if (inputStream != null) {
            inputStream.close();
        }
        if (outputStream != null) {
            outputStream.close();
        }
    }

}