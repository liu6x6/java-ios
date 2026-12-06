package com.xiao.ios.remote;

import com.xiao.ios.exceptions.XPCException;
import com.xiao.ios.remote.XPC.XPCConverter;
import com.xiao.ios.remote.XPC.XPCDictionary;
import com.xiao.ios.remote.XPC.XPCWrapper;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.HexDump;
import com.xiao.ios.usbmuxd.DeviceEndpoints;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http2.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RemoteXPCConnection {

    private static final Logger logger = LoggerFactory.getLogger(RemoteXPCConnection.class);

    public final String host;
    public final int port;

    private static final String HTTP2_MAGIC = "PRI * HTTP/2.0\r\n\r\nSM\r\n\r\n";
    private static final int DEFAULT_SETTINGS_MAX_CONCURRENT_STREAMS = 100;
    private static final int DEFAULT_SETTINGS_INITIAL_WINDOW_SIZE = 1048576;
    private static final int DEFAULT_WIN_SIZE_INCR = 983041;

    public final Http2FrameStream rootChannelStream = new Http2FrameStream() {
        @Override
        public int id() {
            return 1;
        }

        @Override
        public Http2Stream.State state() {
            return Http2Stream.State.IDLE;
        }
    };
    public Bootstrap bootstrap = new Bootstrap();
    public final NioEventLoopGroup nioEventLoopGroup = new NioEventLoopGroup(10);
    public final Map<Object, Long> nextMessageId = new HashMap<>();
    // map for XPC message
    public Map<Long,Object> messageMap = new HashMap<>();
    public Map<Long,Object> messageMap3 = new HashMap<>(); // for channel3

    private volatile Map<String, Object> peerInfo = new HashMap<>();
    public final Map<String, Object> replyMapping = new HashMap<>();

    private volatile Channel http2ConnectionChannel;
    private Http2StreamChannel replyStreamChannel;


    public Map<String, Object> getPeerInfo() {
        return this.peerInfo;
    }

    public void clearPeerInfo() {
        this.peerInfo = new HashMap<>();
    }

    public void publishPeerInfo(Map<String, Object> values) {
        Map<String, Object> complete = new HashMap<>(this.peerInfo);
        complete.putAll(values);
        this.peerInfo = complete;
    }

    public RemoteXPCConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void connect() {
        if (this.http2ConnectionChannel != null) {
            this.http2ConnectionChannel.close();
        }
        this.bootstrap = new Bootstrap();
        clearPeerInfo();
        this.replyMapping.clear();
        this.messageMap.clear();
        this.bootstrap.group(this.nioEventLoopGroup);
        this.bootstrap.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000);
        this.bootstrap.handler(new Http2ClientChannelInitializer(this));
        try {
            if (DeviceEndpoints.isUserspace(this.host)) {
                // Authenticate and finish the virtual TCP handshake before HTTP/2 channelActive.
                SocketChannel socket = DeviceEndpoints.connectChannel(this.host, this.port);
                try {
                    this.bootstrap.channelFactory(() -> new NioSocketChannel(socket));
                    this.http2ConnectionChannel = this.bootstrap.register().syncUninterruptibly().channel();
                } catch (RuntimeException e) {
                    try { socket.close(); } catch (IOException closeError) { e.addSuppressed(closeError); }
                    throw e;
                }
            } else {
                this.bootstrap.channel(NioSocketChannel.class);
                this.bootstrap.remoteAddress(this.host, this.port);
                this.http2ConnectionChannel = this.bootstrap.connect().syncUninterruptibly().channel();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot connect to device XPC service", e);
        }
    }

    public void close() {
        if (this.http2ConnectionChannel != null) {
            this.http2ConnectionChannel.close();
        }
        this.nioEventLoopGroup.shutdownGracefully();
    }


    // TBD wait 1 second is not so good
    // need better way to handle it
    public Map sendAndReceive(Map<String, Object> params) throws XPCException, InterruptedException {
        Thread.sleep(500);
       long messageId = sendRequest(params,true);
        logger.info("after sendMessage successed , msgId = {}",messageId);
        messageId ++;
        Thread.sleep(500);
        // here we got an XPCDictionary
        XPCDictionary xpcDictionary = (XPCDictionary)messageMap3.remove(messageId);
        Map response = XPCConverter.convertToMap(xpcDictionary); // should be HashMap
        return response;

    }

    public HashMap getMessage3(long messageId) throws XPCException, InterruptedException {

        Thread.sleep(1000);
        HashMap response =(HashMap) messageMap3.remove(messageId); // should be HashMap
        return response;

    }

    public long sendRequest(Map<String, Object> params, XPCWrapper.XPCFlags flag) throws XPCException {
        this.replyMapping.clear();
        List<XPCWrapper.XPCFlags> flagsList = new ArrayList<>();
        flagsList.add(XPCWrapper.XPCFlags.ALWAYS_SET);
        if (!params.isEmpty()) { flagsList.add(XPCWrapper.XPCFlags.DATA_PRESENT); }
        flagsList.add(flag);
//        if (wantingReply) { flagsList.add(XPCWrapper.XPCFlags.WANTING_REPLY); }
        XPCDictionary xpcDictionary = XPCConverter.toXPCDictionary(params);
        Long messageId = nextMessageId.get(rootChannelStream);
        logger.info("***** Tx message: id = {}", messageId);
        ByteBuf byteBuf = Unpooled.wrappedBuffer(XPCWrapper.bytes(messageId, xpcDictionary, flagsList.toArray(new XPCWrapper.XPCFlags[0])));
        Http2DataFrame requestFrame = new DefaultHttp2DataFrame(byteBuf).stream(rootChannelStream);
        sendFrame(http2ConnectionChannel, requestFrame);
        return messageId;
    }

    public long sendRequest0(Map<String, Object> params, boolean wantingReply) throws XPCException {
        this.replyMapping.clear();
        List<XPCWrapper.XPCFlags> flagsList = new ArrayList<>();
        flagsList.add(XPCWrapper.XPCFlags.ALWAYS_SET);
        if (!params.isEmpty()) { flagsList.add(XPCWrapper.XPCFlags.DATA_PRESENT); }
        if (wantingReply) { flagsList.add(XPCWrapper.XPCFlags.WANTING_REPLY); }
        XPCDictionary xpcDictionary = XPCConverter.toXPCDictionary(params);
        Long messageId = nextMessageId.get(rootChannelStream);
        logger.info("***** Tx0 message: id = {}", messageId);
        ByteBuf byteBuf = Unpooled.wrappedBuffer(XPCWrapper.bytes(messageId, xpcDictionary, flagsList.toArray(new XPCWrapper.XPCFlags[0])));
        Http2DataFrame requestFrame = new DefaultHttp2DataFrame(byteBuf).stream(rootChannelStream);
        sendFrame(http2ConnectionChannel, requestFrame);
        return messageId;
    }

    // for test only
    public static  byte[] beforeSendRequest(Map<String,Object> params, boolean wantingReply,long messageId) throws Exception {
        List<XPCWrapper.XPCFlags> flagsList = new ArrayList<>();
        flagsList.add(XPCWrapper.XPCFlags.ALWAYS_SET);
        if (!params.isEmpty()) { flagsList.add(XPCWrapper.XPCFlags.DATA_PRESENT); }
        if (wantingReply) { flagsList.add(XPCWrapper.XPCFlags.WANTING_REPLY); }
        XPCDictionary xpcDictionary = XPCConverter.toXPCDictionary(params);
        logger.info("***** Tx message: id = {}", messageId);
        ByteBuf byteBuf = Unpooled.wrappedBuffer(XPCWrapper.bytes(messageId, xpcDictionary, flagsList.toArray(new XPCWrapper.XPCFlags[0])));
        return byteBuf.array();
    }

    public long sendRequest(Map<String, Object> params, boolean wantingReply) throws XPCException {
        this.replyMapping.clear();
        List<XPCWrapper.XPCFlags> flagsList = new ArrayList<>();
        flagsList.add(XPCWrapper.XPCFlags.ALWAYS_SET);
        if (!params.isEmpty()) { flagsList.add(XPCWrapper.XPCFlags.DATA_PRESENT); }
        if (wantingReply) { flagsList.add(XPCWrapper.XPCFlags.WANTING_REPLY); }
        XPCDictionary xpcDictionary = XPCConverter.toXPCDictionary(params);
        Long messageId = nextMessageId.get(rootChannelStream);
        logger.info("***** Tx message: id = {}", messageId);
        ByteBuf byteBuf = Unpooled.wrappedBuffer(XPCWrapper.bytes(messageId, xpcDictionary, flagsList.toArray(new XPCWrapper.XPCFlags[0])));
        Http2DataFrame requestFrame = new DefaultHttp2DataFrame(byteBuf).stream(rootChannelStream);
        sendFrame(http2ConnectionChannel, requestFrame);
        return messageId;
    }

    public void handshake() throws XPCException {
        http2ConnectionChannel.writeAndFlush(HTTP2_MAGIC.getBytes());
        //prepare the root stream (stream id 1)
        nextMessageId.put(rootChannelStream, 0L);
        Http2Settings settings = Http2Settings.defaultSettings();
        settings.maxConcurrentStreams(DEFAULT_SETTINGS_MAX_CONCURRENT_STREAMS);
        settings.initialWindowSize(DEFAULT_SETTINGS_INITIAL_WINDOW_SIZE);
        Http2SettingsFrame settingsFrame = new DefaultHttp2SettingsFrame(settings);
        sendFrame(http2ConnectionChannel, settingsFrame);

        // this window update frame applies to the connection as a whole (i.e., with a stream ID of 0).
        Http2WindowUpdateFrame windowUpdateFrame = new DefaultHttp2WindowUpdateFrame(DEFAULT_WIN_SIZE_INCR);
        sendFrame(http2ConnectionChannel, windowUpdateFrame);

        //prepare reply stream (stream id 3)
        final Http2StreamChannelBootstrap streamChannelBootstrap = new Http2StreamChannelBootstrap(http2ConnectionChannel);
        replyStreamChannel = streamChannelBootstrap.open().syncUninterruptibly().getNow();
        replyStreamChannel.pipeline().addLast(new Stream3FrameHandler());
        nextMessageId.put(replyStreamChannel, 0L);

        final DefaultHttp2Headers headers = new DefaultHttp2Headers();
        Http2HeadersFrame headersFrame = new DefaultHttp2HeadersFrame(headers).stream(rootChannelStream);
        sendFrame(http2ConnectionChannel, headersFrame);

        //send a empty request via root stream byte 44
        Map<String, Object> params = new HashMap<>();
        sendRequest(params, false);
        nextMessageId.compute(rootChannelStream, (key, value) -> (value == null) ? 0 : value + 1);


        //reply stream handshake
        Http2Headers headers2 = new DefaultHttp2Headers();
        Http2HeadersFrame headersFrame2 = new DefaultHttp2HeadersFrame(headers2, false);
        sendFrame(replyStreamChannel, headersFrame2);

        Http2DataFrame replyStreamDataFrame = new DefaultHttp2DataFrame(
                Unpooled.wrappedBuffer(XPCWrapper.flagsOnly(XPCWrapper.XPCFlags.INIT_HANDSHAKE, XPCWrapper.XPCFlags.ALWAYS_SET))
        );
        sendFrame(replyStreamChannel, replyStreamDataFrame);
        nextMessageId.compute(replyStreamChannel, (key, value) -> (value == null) ? 0 : value + 1);


        // Create a new data frame with the serialized XpcWrapper byte
        // 0x201, better to put this one in the end
        Http2DataFrame onlyFlagsFrame = new DefaultHttp2DataFrame(
                Unpooled.wrappedBuffer(XPCWrapper.flagsOnly(XPCWrapper.XPCFlags.UNDEFINED))
        ).stream(rootChannelStream);
        sendFrame(http2ConnectionChannel, onlyFlagsFrame);
        nextMessageId.compute(replyStreamChannel, (key, value) -> (value == null) ? 0 : value + 1);

    }

    public void handshake(Channel channel) throws XPCException {
        this.http2ConnectionChannel = channel;
        handshake();
    }

    private void sendFrame(Channel channel, Http2Frame http2Frame) {
        channel.writeAndFlush(http2Frame);
    }

    private class Stream3FrameHandler extends SimpleChannelInboundHandler<Http2Frame> {
        boolean needaReadMore = false;
        long total = 0;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        @Override
        protected void channelRead0(ChannelHandlerContext channelHandlerContext, Http2Frame http2Frame) throws XPCException {
            logger.info("+++++++ ReplyStreamFrameHandler receive frame.name  = {}",http2Frame.name());

            if (http2Frame instanceof DefaultHttp2DataFrame defaultHttp2DataFrame) {
                ByteBuf content = defaultHttp2DataFrame.content();
                byte[] bytes = new byte[content.readableBytes()];
                content.readBytes(bytes);
                try {
                    logger.info("+++++++++bytes: \n{} ", HexDump.hexDump2(bytes));

                }catch (Exception ignored) {}

                // check if it's XPCWrapper magic
                if (!needaReadMore) {
                    // read length
                   long length = ByteArrayUtil.readLong(bytes,8);
                    total = length;
                    if (length > bytes.length) {
                        logger.info("data is not complicate");
                        byteArrayOutputStream.writeBytes(bytes);
                        needaReadMore = true;
                    } else {

                        createWrapper(bytes);
                    }

                } else {
                    if (total > byteArrayOutputStream.size() + bytes.length) {
                        byteArrayOutputStream.writeBytes(bytes);

                    } else  {
                        byteArrayOutputStream.writeBytes(bytes);
                        byte[] d = byteArrayOutputStream.toByteArray();
                        createWrapper(d);

                        needaReadMore = false;
                        byteArrayOutputStream.reset();
                        total = 0;
                    }


                }

            }
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
            logger.error("ReplyStreamFrameHandler exception caught!", cause);
            super.exceptionCaught(ctx, cause);
        }

        private XPCWrapper createWrapper(byte[] bytes) throws XPCException {
            XPCWrapper object = XPCWrapper.from(bytes);
            if (object.payload == null || object.payload.value().isEmpty()) {
                return null;
            }
            nextMessageId.put(replyStreamChannel, object.messageId + 1);
            messageMap3.put(object.messageId+1,object.payload);
            logger.info("++++++++ object data = {}", object.payload.value());
            return object;
        }
    }
}