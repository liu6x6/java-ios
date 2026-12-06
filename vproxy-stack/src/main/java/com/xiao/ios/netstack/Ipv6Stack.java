package com.xiao.ios.netstack;

import io.vproxy.base.component.elgroup.EventLoopGroup;
import io.vproxy.base.connection.NetEventLoop;
import io.vproxy.base.util.Annotations;
import io.vproxy.base.util.ByteArray;
import io.vproxy.base.util.Network;
import io.vproxy.base.util.exception.AlreadyExistException;
import io.vproxy.base.util.exception.ClosedException;
import io.vproxy.component.secure.SecurityGroup;
import io.vproxy.vfd.IP;
import io.vproxy.vfd.IPPort;
import io.vproxy.vfd.IPv6;
import io.vproxy.vfd.MacAddress;
import io.vproxy.vpacket.EthernetPacket;
import io.vproxy.vpacket.PacketDataBuffer;
import io.vproxy.vswitch.Switch;
import io.vproxy.vswitch.VirtualNetwork;
import io.vproxy.vswitch.iface.ProgramIface;
import io.vproxy.vswitch.plugin.FilterResult;

import java.io.Closeable;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class Ipv6Stack implements Closeable {
    private static final byte[] LOCAL_MAC = {2, 0, 0, 0, 0, 1};
    private static final byte[] PEER_MAC = {2, 0, 0, 0, 0, 2};
    private final EventLoopGroup group = new EventLoopGroup("ios-userspace");
    private Switch sw;
    private NetEventLoop loop;
    private VirtualNetwork network;
    private ProgramIface iface;
    private final int mtu;
    private boolean closed;

    public Ipv6Stack(String localAddress, String peerAddress, int mtu, Consumer<byte[]> output) throws IOException {
        if (mtu < 1280 || mtu > 65575) {
            throw new IOException("Invalid IPv6 tunnel MTU: " + mtu);
        }
        this.mtu = mtu;
        if (!(IP.from(localAddress) instanceof IPv6) || !(IP.from(peerAddress) instanceof IPv6)) {
            throw new IOException("Userspace tunnel endpoints must be IPv6 addresses");
        }
        try {
            loop = group.add("ios-packets");
            sw = new Switch("ios", new IPPort("127.0.0.1", 0), group,
                    300000, 300000, new SecurityGroup("ios-local-only", false));
            sw.start();
            execute(() -> {
                network = sw.addNetwork(1, Network.from("0.0.0.0/0"),
                        Network.from("::/0"), new Annotations());
                network.addIp(IP.from(localAddress), new MacAddress(LOCAL_MAC), new Annotations());
                iface = sw.addProgramIface("device", 1);
                iface.getParams().setBaseMTU(mtu);
                network.arpTable.record(new MacAddress(PEER_MAC), IP.from(peerAddress), true);
                network.macTable.record(new MacAddress(PEER_MAC), iface, true);
                // Intercept egress before ProgramIface's unbounded diagnostic queue.
                iface.addEgressFilter((helper, packet) -> {
                    byte[] ethernet = packet.pkt.getRawPacket(0).toJavaArray();
                    if (ethernet.length >= 14 && ethernet[12] == (byte) 0x86
                            && ethernet[13] == (byte) 0xdd) {
                        output.accept(java.util.Arrays.copyOfRange(ethernet, 14, ethernet.length));
                    }
                    return FilterResult.DROP;
                });
                return null;
            });
        } catch (IOException | AlreadyExistException | ClosedException | RuntimeException | LinkageError e) {
            close();
            throw new IOException("Cannot initialize the vproxy IPv6 stack", e);
        }
    }

    public void inject(byte[] packet) throws IOException {
        Ipv6Packets.validate(packet, mtu);
        byte[] ethernet = new byte[14 + packet.length];
        System.arraycopy(LOCAL_MAC, 0, ethernet, 0, 6);
        if (packet[24] == (byte) 0xff) {
            ethernet[0] = 0x33;
            ethernet[1] = 0x33;
            System.arraycopy(packet, 36, ethernet, 2, 4);
        }
        System.arraycopy(PEER_MAC, 0, ethernet, 6, 6);
        ethernet[12] = (byte) 0x86;
        ethernet[13] = (byte) 0xdd;
        System.arraycopy(packet, 0, ethernet, 14, packet.length);
        EthernetPacket frame = new EthernetPacket();
        String error = frame.from(new PacketDataBuffer(ByteArray.from(ethernet)));
        if (error != null) {
            throw new IOException("Invalid device packet: " + error);
        }
        execute(() -> {
            iface.injectPacket(frame);
            return null;
        });
    }

    public NetEventLoop eventLoop() {
        return loop;
    }

    public VirtualNetwork network() {
        return network;
    }

    public <T> T execute(Callable<T> operation) throws IOException {
        CompletableFuture<T> result = new CompletableFuture<>();
        synchronized (this) {
            if (closed) {
                throw new IOException("Userspace IPv6 stack is closed");
            }
            loop.getSelectorEventLoop().runOnLoop(() -> {
                try {
                    result.complete(operation.call());
                } catch (Exception | LinkageError e) {
                    result.completeExceptionally(e);
                }
            });
        }
        try {
            return result.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new java.io.InterruptedIOException("Interrupted while accessing the IPv6 stack");
        } catch (ExecutionException e) {
            throw new IOException("IPv6 stack operation failed", e.getCause());
        }
    }

    @Override
    public void close() {
        CompletableFuture<Void> stopped = new CompletableFuture<>();
        synchronized (this) {
            if (closed) {
                return;
            }

            closed = true;
            if (loop != null) {
                loop.getSelectorEventLoop().runOnLoop(() -> {
                    try {
                        if (sw != null) {
                            sw.destroy();
                        }
                    } finally {
                        stopped.complete(null);
                    }
                });
            } else {
                stopped.complete(null);
            }
        }
        stopped.join();
        group.close();
    }

    public synchronized boolean isClosed() {
        return closed;
    }
}
