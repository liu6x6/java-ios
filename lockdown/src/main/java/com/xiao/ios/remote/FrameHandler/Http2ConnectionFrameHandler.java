package com.xiao.ios.remote.FrameHandler;

import com.xiao.ios.remote.RemoteXPCConnection;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http2.Http2Frame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Http2ConnectionFrameHandler extends SimpleChannelInboundHandler<Http2Frame> {

    private static final Logger logger = LoggerFactory.getLogger(Http2ConnectionFrameHandler.class);

    public final RemoteXPCConnection remoteXPCConnection;

    public Http2ConnectionFrameHandler(RemoteXPCConnection remoteXPCConnection) {
        this.remoteXPCConnection = remoteXPCConnection;
    }

    @Override
    public void channelActive(ChannelHandlerContext channelHandlerContext) throws Exception {
        logger.info("Http2ConnectionFrameHandler call handshake");
        this.remoteXPCConnection.handshake(channelHandlerContext.channel());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, Http2Frame http2Frame) { // ignore settings frame
        logger.info("Http2ConnectionFrameHandler got http2Frame.name = {}",http2Frame.name());
    }


    @Override
    public void exceptionCaught(ChannelHandlerContext channelHandlerContext, Throwable cause) throws Exception {
        logger.error("exceptionCaught", cause);
        super.exceptionCaught(channelHandlerContext, cause);
    }
}
