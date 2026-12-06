package io.vproxy.vswitch.node;

import io.vproxy.vpacket.conntrack.tcp.Segment;
import io.vproxy.vswitch.PacketBuffer;
import io.vproxy.vpacket.conntrack.tcp.TcpUtils;

public final class TcpHalfCloseInput {
    private TcpHalfCloseInput() {}

    public static void accept(TcpStack stack, PacketBuffer packet) {
        var data = packet.tcpPkt.getData();
        if (data != null && data.length() > 0) {
            long sequence = TcpUtils.extendSeq(packet.tcp.receivingQueue.getExpectingSeq(),
                    packet.tcpPkt.getSeqNum());
            packet.tcp.receivingQueue.store(new Segment(sequence, data.copy()));
            stack.tcpAck(packet.network, packet.tcp);
        }
    }
}
