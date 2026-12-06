package com.xiao.ios.remote.FrameHandler;

import com.xiao.ios.remote.XPC.XPCConverter;
import com.xiao.ios.remote.XPC.XPCWrapper;
import com.xiao.ios.remote.RemoteXPCConnection;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http2.DefaultHttp2DataFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.util.Map;

public class Http2StreamFrameHandler extends SimpleChannelInboundHandler<Object> {

    private static final Logger logger = LoggerFactory.getLogger(Http2StreamFrameHandler.class);

    private final RemoteXPCConnection remoteXPCConnection;
    private byte[] cachedBytes;

    public Http2StreamFrameHandler(RemoteXPCConnection remoteXPCConnection) {
        this.remoteXPCConnection = remoteXPCConnection;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, Object o) throws Exception {
        logger.info("***** Rx message Object = {}", o.toString());

        if (o instanceof DefaultHttp2DataFrame defaultHttp2DataFrame) {
            ByteBuf content = defaultHttp2DataFrame.content();
            byte[] bytes = new byte[content.readableBytes()];
            content.readBytes(bytes);

            if (cachedBytes != null) {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byteArrayOutputStream.write(cachedBytes);
                byteArrayOutputStream.write(bytes);
                bytes = byteArrayOutputStream.toByteArray();
                cachedBytes = null;
            }
            XPCWrapper xpcWrapper;
            try {
                xpcWrapper = XPCWrapper.from(bytes);
            } catch (Exception e) {
                this.cachedBytes = bytes;
                return;
            }
            logger.info("***** Rx message: id = {}", xpcWrapper.messageId);
            if (xpcWrapper.payload == null || xpcWrapper.payload.value().isEmpty()) {
                logger.info("***** Rx xpcWrapper.payload == null ");
                return;
            }
            if (xpcWrapper.payload.toString().length() > 500) {
                // log will be to big
                logger.info("***** Rx message.key.size = {}", xpcWrapper.payload.value().keySet().size());
            } else {
                logger.info("***** Rx message: = {}", xpcWrapper.payload);
            }

            Map<String, Object> objectMap = XPCConverter.convertToMap(xpcWrapper.payload);
            this.remoteXPCConnection.nextMessageId.put(this.remoteXPCConnection.rootChannelStream, xpcWrapper.messageId + 1);
            // using this one to save message for communcation
            this.remoteXPCConnection.messageMap.put(xpcWrapper.messageId,objectMap);
            if (xpcWrapper.flags.contains(XPCWrapper.XPCFlags.DATA_PRESENT)) {
                if (objectMap.getOrDefault("MessageType", "").equals("Handshake")) {
                    this.remoteXPCConnection.publishPeerInfo(objectMap);
                } else {
                    this.remoteXPCConnection.replyMapping.putAll(objectMap);
                }
            }

            if (xpcWrapper.messageId == 0 && objectMap.get("ServiceVersion") != null) {
                this.remoteXPCConnection.publishPeerInfo(objectMap);
            }
        }
    }


    @Override
    public void exceptionCaught(ChannelHandlerContext channelHandlerContext, Throwable cause) throws Exception {
        logger.error("Http2StreamFrameHandler {}", channelHandlerContext, cause);
        super.exceptionCaught(channelHandlerContext, cause);
    }
}
