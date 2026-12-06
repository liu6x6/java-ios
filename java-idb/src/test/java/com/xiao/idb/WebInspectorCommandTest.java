package com.xiao.idb;

import com.google.gson.JsonObject;
import com.xiao.ios.webinspector.*;
import org.mockito.MockedStatic;
import org.testng.annotations.Test;
import picocli.CommandLine;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.testng.Assert.*;

public class WebInspectorCommandTest {
    @Test
    public void requiresExplicitDeviceAndValidTimeoutBeforeConnecting() {
        try (MockedStatic<WebInspector> factory = mockStatic(WebInspector.class)) {
            CommandLine command = new CommandLine(new WebInspectorCommand()).setErr(new PrintWriter(new StringWriter()));
            assertNotEquals(command.execute("pages"), 0);
            assertNotEquals(command.execute("-u", "test-device", "--timeout", "301", "pages"), 0);
            assertEquals(command.execute("--help"), 0);
            factory.verifyNoInteractions();
        }
    }

    @Test
    public void listsQualifiedTargetIdsAndClosesConnection() throws Exception {
        WebInspector inspector = mock(WebInspector.class);
        Target target = new Target(new Target.Application("PID:7", "test.app", "App", ""),
                new Target.Page(1, "WIRTypeWebPage", "Title", "https://example.test", "", "", ""));
        when(inspector.targets()).thenReturn(List.of(target));
        try (MockedStatic<WebInspector> factory = mockStatic(WebInspector.class)) {
            factory.when(() -> WebInspector.open("test-device", Duration.ofSeconds(15))).thenReturn(inspector);
            StringWriter output = new StringWriter();
            CommandLine command = new CommandLine(new WebInspectorCommand()).setOut(new PrintWriter(output));
            assertEquals(command.execute("pages", "-u", "test-device"), 0);
            assertTrue(output.toString().contains("\"targetId\":\"PID:7:1\""));
            verify(inspector).close();
        }
    }

    @Test
    public void evaluatesAndReturnsNonzeroForProtocolFailure() throws Exception {
        WebInspector inspector = mock(WebInspector.class);
        InspectorSession session = mock(InspectorSession.class);
        when(inspector.inspect("PID:7:1")).thenReturn(session);
        when(session.evaluate("1+1", true)).thenReturn(new JsonObject());
        when(session.evaluate("failure", true)).thenThrow(new IOException("WebInspector command timed out"));
        try (MockedStatic<WebInspector> factory = mockStatic(WebInspector.class)) {
            factory.when(() -> WebInspector.open("test-device", Duration.ofSeconds(15))).thenReturn(inspector);
            StringWriter errors = new StringWriter();
            CommandLine command = new CommandLine(new WebInspectorCommand()).setErr(new PrintWriter(errors));
            assertEquals(command.execute("-u", "test-device", "eval", "PID:7:1", "1+1"), 0);
            assertNotEquals(command.execute("-u", "test-device", "eval", "PID:7:1", "failure"), 0);
            assertTrue(errors.toString().contains("timed out"));
            verify(session, times(2)).close();
            verify(inspector, times(2)).close();
        }
    }
}
