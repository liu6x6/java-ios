package com.xiao.idb;

import com.xiao.idb.utils.XPCHelper;
import com.xiao.ios.tools.IdevicescreenshotXPC;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import picocli.CommandLine;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.testng.Assert.*;

public class ScreenshotCommandTest {
    @Test
    public void screenshotFailureHasNonzeroExitAndDoesNotCreateFile() throws Exception {
        Path folder = Files.createTempDirectory("idb-screenshot-test");
        Path output = folder.resolve("screen.png");
        try (MockedStatic<XPCHelper> helper = mockStatic(XPCHelper.class);
             MockedConstruction<IdevicescreenshotXPC> tools = mockConstruction(IdevicescreenshotXPC.class,
                     (tool, context) -> when(tool.takeScreenshot()).thenThrow(new IOException("DTX connection closed")))) {
            helper.when(() -> XPCHelper.isVersionGreatThan17("test-device")).thenReturn(true);
            StringWriter errors = new StringWriter();
            int result = new CommandLine(new ScreenshotCommand()).setErr(new PrintWriter(errors))
                    .execute("-u", "test-device", output.toString());
            assertNotEquals(result, 0);
            assertFalse(Files.exists(output));
            assertTrue(errors.toString().contains("DTX connection closed"));
        } finally {
            Files.deleteIfExists(output);
            Files.delete(folder);
        }
    }

    @DataProvider
    public Object[][] images() {
        return new Object[][]{{new byte[0], false}, {new byte[]{1, 2, 3}, true}};
    }

    @Test(dataProvider = "images")
    public void onlyWritesNonemptyScreenshot(byte[] data, boolean success) throws Exception {
        Path folder = Files.createTempDirectory("idb-screenshot-test");
        Path output = folder.resolve("screen.png");
        try (MockedStatic<XPCHelper> helper = mockStatic(XPCHelper.class);
             MockedConstruction<IdevicescreenshotXPC> tools = mockConstruction(IdevicescreenshotXPC.class,
                     (tool, context) -> when(tool.takeScreenshot()).thenReturn(data))) {
            helper.when(() -> XPCHelper.isVersionGreatThan17("test-device")).thenReturn(true);
            int result = new CommandLine(new ScreenshotCommand()).setErr(new PrintWriter(new StringWriter()))
                    .execute("-u", "test-device", output.toString());
            assertEquals(result == 0, success);
            assertEquals(Files.exists(output), success);
            if (success) {
                assertEquals(Files.readAllBytes(output), data);
            }
        } finally {
            Files.deleteIfExists(output);
            Files.delete(folder);
        }
    }
}
