package com.xiao.ios.remote;

import com.xiao.ios.remote.FrameHandler.Http2ConnectionFrameHandler;
import com.xiao.ios.remote.FrameHandler.Http2StreamFrameHandler;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http2.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Http2ClientChannelInitializer extends ChannelInitializer<Channel> {

    private static final Logger logger = LoggerFactory.getLogger(Http2ClientChannelInitializer.class);

    public final RemoteXPCConnection remoteXPCConnection;

    public Http2ClientChannelInitializer(RemoteXPCConnection remoteXPCConnection) {
        this.remoteXPCConnection = remoteXPCConnection;
    }

    @Override
    protected void initChannel(Channel channel) {
        Http2Settings http2Settings = Http2Settings.defaultSettings();
        Http2FrameCodec http2FrameCodec = Http2FrameCodecBuilder.forClient().initialSettings(http2Settings).build();
        channel.pipeline().addLast(http2FrameCodec);
        Http2MultiplexHandler http2MultiplexHandler = new Http2MultiplexHandler(
            new SimpleChannelInboundHandler<Object>() {
                @Override
                protected void channelRead0(ChannelHandlerContext channelHandlerContext, Object o) {
                    logger.info("Received unhandled object {} on channelRead0", o);
                }
            },
            new Http2StreamFrameHandler(this.remoteXPCConnection)
        );
        channel.pipeline().addLast(http2MultiplexHandler);
        channel.pipeline().addLast(new Http2ConnectionFrameHandler(this.remoteXPCConnection));
    }
}
