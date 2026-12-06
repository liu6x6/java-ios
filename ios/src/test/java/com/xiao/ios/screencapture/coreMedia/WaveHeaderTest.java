package com.xiao.ios.screencapture.coreMedia;

//import ch.qos.logback.core.encoder.ByteArrayUtil;
import com.xiao.ios.screencapture.coreMedia.WaveFormat.WaveHeader;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class WaveHeaderTest {

    private static String expectedBytes = "524946461802000057415645666d7420100000000100020080bb000000ee02000400100064617461f401000044616e69656c";

    private static Logger logger = LoggerFactory.getLogger(WaveHeaderTest.class);
    @BeforeMethod
    public void setUp() {

    }

    @Test
    public void testWaveHeader() {
        byte[] headerPlaceholder = new byte[44];
        // temp file golangtemp?

        Path tempFilePath = null;
        try {
            // Create a temporary file
            tempFilePath = Files.createTempFile("javaTemp", ".tmp");
            System.out.println(tempFilePath.toAbsolutePath());

            File tempFile = tempFilePath.toFile();

            WaveHeader waveHeader = new WaveHeader();
            // Write the placeholder header to the file
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                fos.write(headerPlaceholder);
                fos.write("Daniel".getBytes());
            } catch (IOException e) {
                logger.error(e.getMessage());
                e.printStackTrace();
            }
            WaveHeader.writeWavHeader(500,new File(tempFile.getAbsolutePath()));

            // Read the file content
            byte[] dat = Files.readAllBytes(tempFilePath);
           logger.info("read the fileHex data = \n{}", HexDump.hexDump2(dat));

            // Expected bytes (hex string)
            byte[] expectedBytes1 = ByteArrayUtil.hexStringToBytes(expectedBytes);
            logger.info("expectedBytes = \n{}", HexDump.hexDump2(expectedBytes1));

            // Compare the file content to the expected bytes
            Assert.assertEquals(expectedBytes1, dat);

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            // Clean up: delete the temporary file
            if (tempFilePath != null) {
                try {
                    Files.delete(tempFilePath);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

    }


}
