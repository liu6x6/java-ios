package com.xiao.ios.lockdown.lockdownService.instrument;

import com.dd.plist.NSNumber;
import com.dd.plist.NSString;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessage;
import com.xiao.ios.usbmuxd.MuxdClient;
import com.xiao.ios.usbmuxd.MuxdDeviceClientFactory;
import com.xiao.ios.usbmuxd.MuxdDeviceInfos;

import com.xiao.ios.rsd.RSDClient;
import com.xiao.ios.lockdown.lockdownService.base.BaseLockdownClient;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.exceptions.DeviceScreenLockException;
import com.xiao.ios.exceptions.RemoteServiceConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

public class InstrumentsServer extends BaseLockdownClient {
    private static final Logger logger = LoggerFactory.getLogger(InstrumentsServer.class);
    private final DTXMessageStream stream;
    private final MuxdDeviceInfos device;
    private boolean isRunning = false;

    private final Lock lock = new ReentrantLock();
    private int messageIndex = 1;

    private final Map<String, Integer> channels = new HashMap<>();
    private final ArrayList<Consumer<Exception>> abortCallbacks = new ArrayList<>();
    private final Map<String, Consumer<DTXMessage>> selectorCallbacks = new HashMap<>();
    private final Map<Integer, Consumer<DTXMessage>> channelCallbacks = new HashMap<>();
    private final Map<Integer, BlockingQueue<DTXMessage>> replyQueues = new ConcurrentHashMap<>();
    private final CountDownLatch done = new CountDownLatch(1);

    private final boolean isiOSGreaterThan14;


    private InstrumentsServer(MuxdDeviceInfos device, LockdownClient lockdownClient) {
        super(lockdownClient);
        this.device = device;
        this.isiOSGreaterThan14 = isIosBiggerThan14(device);

        stream = new DTXMessageStream(getLockdownStream());
        if (!isiOSGreaterThan14) {
            stream.getRawStream().bypassSSL(true);
            logger.info("disable bypass ssl");
        }
    }

    private InstrumentsServer(MuxdDeviceInfos device, LockdownStream lockdownStream) {
        super(lockdownStream);
        this.device = device;
        this.isiOSGreaterThan14 = true;

        stream = new DTXMessageStream(getLockdownStream());
        registerPublishedCapabilitiesCallback();
        start();
    }

    public static InstrumentsServer create(MuxdDeviceInfos device) throws IOException, DeviceScreenLockException {
        try (MuxdClient client = MuxdDeviceClientFactory.create(device.getUDID(), "InstrumentsServer")) {
            LockdownClient lockdownClient = LockdownClient.connectService(device, getServiceName(device),client);
            InstrumentsServer server = new InstrumentsServer(device, lockdownClient);
            server.start();
            return server;
        }
    }

    public static InstrumentsServer create(MuxdDeviceInfos device, String rsdHost, int rsdPort) throws RemoteServiceConnectionException {
        LockdownStream lockdownStream = RSDClient.createRSDLockdownStream(rsdHost, rsdPort, "InstrumentsServer");
        InstrumentsServer server = new InstrumentsServer(device, lockdownStream);
        server.start();
        return server;
    }

    private static String getServiceName(MuxdDeviceInfos device) {
        return isIosBiggerThan14(device) ? Instruments.SERVICE_NAME_IOS_14 : Instruments.SERVICE_NAME;
    }

    private boolean start() {
        logger.info("Starting with device: {}", this.device);
        if(isRunning) {
            return true;
        }
        isRunning = true;
        new Thread(this::receiveDtxMessage, "InstrumentServer").start();
        logger.info("start receive message thread");
        try {
            while (!done.await(3, TimeUnit.SECONDS)) {
                logger.warn("[WARN] timeout waiting capabilities");//this seems doesn't matter
                return false;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        logger.info("received capabilities");
        return true;
    }

    public DTXMessageStream getStream() {
        return stream;
    }

    public void stop() {
        isRunning = false;
    }


    @Override
    public void close() throws IOException {
        stream.getRawStream().close();
    }

    public void registerPublishedCapabilitiesCallback() {
        Consumer<DTXMessage> notifyOfPublishedCapabilities = res -> {
            logger.info("_notifyOfPublishedCapabilities message processed");
            done.countDown();
        };
        registerSelectorCallback("_notifyOfPublishedCapabilities:", notifyOfPublishedCapabilities);
    }

    public void registerAbortCallback(Consumer<Exception> callback) {
        abortCallbacks.add(callback);
    }

    public void registerSelectorCallback(String selector, Consumer<DTXMessage> callback) {
        selectorCallbacks.put(selector, callback);
    }

    //register channel callback
    public void registerChannelCallback(String channel, Consumer<DTXMessage> callback) throws IOException, InterruptedException {
        int channelId = makeChannel(channel);
        channelCallbacks.put(channelId, callback);
    }

    public DTXMessage waitReply(int messageId) throws IOException, InterruptedException {
        BlockingQueue<DTXMessage> replyQueue = replyQueues.get(messageId);
        if (replyQueue == null) {
            throw new IllegalArgumentException("Invalid need replied message ID");
        }
        DTXMessage reply = replyQueue.poll(30 * 1000L, TimeUnit.MILLISECONDS);
        if (reply == null) {
            throw new IOException("Timeout waiting for reply");
        }
        return reply;
    }

    public int makeChannel(String channel) throws IOException, InterruptedException {
        if (channels.containsKey(channel)) {
            return channels.get(channel);
        }
        int channelId = channels.size() + 1;
        List<Object> arguments = Arrays.asList(new NSNumber(channelId), new NSString(channel));
        internalCall(true, 0, "_requestChannelWithCode:identifier:", arguments);
        channels.put(channel, channelId);
        return channelId;
    }

    public DTXMessage call(String channel, String selector, List<Object> arguments, boolean expectReply) throws IOException, InterruptedException {
        int channelId = makeChannel(channel);
        return internalCall(expectReply, channelId, selector, arguments);
    }

    public DTXMessage internalCall(boolean expectReply, int channelId, String selector, List<Object> arguments) throws IOException, InterruptedException {
        lock.lock();
        DTXMessage message = new DTXMessage(selector, arguments);
        message.rawMessageHeader.channelCode = channelId;
        message.rawMessageHeader.identifier = messageIndex;
        message.rawMessageHeader.expectsReply = expectReply ? 1 : 0;

        getStream().sendDTXMessage(message);
        logger.debug("send message on channel:{}, selector:{}, identifier:{}, conversationIndex:{}, arguments:{}, expectsReply:{}", channelId, selector, messageIndex, message.rawMessageHeader.conversationIndex, arguments, expectReply);
        messageIndex += 1;
        if(expectReply) {
            replyQueues.computeIfAbsent(message.rawMessageHeader.identifier, k -> new LinkedBlockingQueue<>());
            DTXMessage ret = waitReply(message.rawMessageHeader.identifier);
            lock.unlock();
            return ret;
        }
        lock.unlock();
        return null;
    }

    private void receiveDtxMessage() {
        logger.info("start to receive message");
        try {
            while (isRunning) {
                DTXMessage dtx =  stream.readDTXMessage();
                String payloadString = "null";
                if(dtx.payloadObject != null) {
                    payloadString = dtx.payloadObject.toString();
                }
                if(dtx.rawMessageHeader.conversationIndex == 1) {
                    replyQueues.computeIfAbsent(dtx.rawMessageHeader.identifier, k -> new LinkedBlockingQueue<>());
                    replyQueues.get(dtx.rawMessageHeader.identifier).put(dtx);
                    logger.debug("self._reply_queues to process");
                }
                else if(channelCallbacks.containsKey(Math.abs(dtx.rawMessageHeader.channelCode))) {
                    logger.debug("channelCallbacks to process");
                    channelCallbacks.get(Math.abs(dtx.rawMessageHeader.channelCode)).accept(dtx);
                }
                else if(selectorCallbacks.containsKey(payloadString)) {
                    logger.debug("selectorCallbacks to process");
                    selectorCallbacks.get(payloadString).accept(dtx);
                } else {
                    //other messages that we don't care for now
                }
            }
            logger.info("instrumentServer stop reading messages");
        } catch (IOException | InstrumentsException e ) {
            logger.error("Read dtx message failed exception: ", e);
            for (Consumer<Exception> callback : abortCallbacks) {
                callback.accept(e);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (NullPointerException e) {
            logger.error("receiveDtxMessage NullPointerException : ", e);
        }
        finally {
            stop();
        }
    }

    public boolean isiOSGreaterThan14() {
        return this.isiOSGreaterThan14;
    }
}
