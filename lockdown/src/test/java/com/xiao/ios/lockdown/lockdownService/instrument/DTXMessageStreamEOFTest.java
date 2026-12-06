package com.xiao.ios.lockdown.lockdownService.instrument;

import com.xiao.ios.lockdown.LockdownStream;
import com.xiao.ios.lockdown.lockdownService.instrument.message.DTXMessageHeader;
import com.xiao.ios.usbmuxd.muxdMessage.Stream;
import org.testng.annotations.Test;

import java.io.EOFException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

public class DTXMessageStreamEOFTest {
    @Test
    public void reportsClosedConnectionInsteadOfNullPointerException() throws Exception {
        Stream raw = mock(Stream.class);
        when(raw.readNBytes(DTXMessageHeader.STRUCT_SIZE)).thenReturn(new byte[0]);
        DTXMessageStream stream = new DTXMessageStream(new LockdownStream(raw));
        EOFException failure = expectThrows(EOFException.class, () -> stream.readDTXMessage(9));
        assertTrue(failure.getMessage().contains("reply 9"));
    }

    @Test
    public void reportsEofAfterReceivingAnUnrelatedMessage() throws Exception {
        Stream raw = mock(Stream.class);
        DTXMessageHeader header = new DTXMessageHeader(true);
        header.identifier = 1;
        when(raw.readNBytes(DTXMessageHeader.STRUCT_SIZE)).thenReturn(header.toBytes(), new byte[0]);
        DTXMessageStream stream = new DTXMessageStream(new LockdownStream(raw));
        expectThrows(EOFException.class, () -> stream.readDTXMessage(2));
    }
}
