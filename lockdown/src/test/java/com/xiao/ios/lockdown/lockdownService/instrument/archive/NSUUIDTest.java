package com.xiao.ios.lockdown.lockdownService.instrument.archive;

import com.dd.plist.BinaryPropertyListWriter;
import com.dd.plist.NSObject;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.archive.NSKeyedArchiver;
import com.xiao.ios.archive.NSKeyedUnarchiver;
import com.xiao.ios.archive.NSUUID;
import com.xiao.ios.util.HexDump;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.UUID;

public class NSUUIDTest {
    private static final Logger logger = LoggerFactory.getLogger(NSUUIDTest.class.getName());

    private String uuidBin;
    private  String uuidBinResourcePath;

    @BeforeMethod
    public void setup() {
        String resourceName = "testUdid.bin";
        String repoPath = this.getClass().getClassLoader().getResource("./").getPath();
        File repoSrcFolder = new File(repoPath).getParentFile().getParentFile();
        String mockResourcesPath = repoSrcFolder.getAbsolutePath() + File.separator + "src" + File.separator + "test" + File.separator + "resources";

        uuidBinResourcePath = mockResourcesPath + File.separator + "uuid" + File.separator;
        uuidBin =  uuidBinResourcePath + resourceName;
    }


    @Test
    public void testUUID() throws Exception {
        UUID uuid = UUID.randomUUID();
        NSUUID nsuuid = new NSUUID(uuid);

       byte[] bytes = NSUUID.getBytesFromUUID(uuid);

        NSObject object = NSKeyedArchiver.archive(nsuuid);

        byte[] payloadData = BinaryPropertyListWriter.writeToArray(object);

        Assert.assertEquals(payloadData.length,238);

        String string = object.toXMLPropertyList();
        logger.info(string);

        NSObject afterUnarchve = NSKeyedUnarchiver.unarchive(object);

        byte[] bytes1 = ((NSUUID)afterUnarchve).getUuidBytes();

        Assert.assertEquals(bytes,bytes1);
//        Assert.assertEquals(afterUnarchve,nsuuid);

    }

    @Test
    public void testUUID_fromFile() throws Exception {
        NSKeyedUnarchiver.registerClass(NSUUID.class);
        File file = new File(uuidBin);

        FileInputStream fileInputStream = new FileInputStream(file);

        // Create a byte array to hold the file data
        byte[] fileData = new byte[(int) fileInputStream.available()];

        // Read all bytes from the file into the byte array
        fileInputStream.read(fileData);

        // Close the FileInputStream
        fileInputStream.close();

        NSObject auxiObject;
        try {
            auxiObject = PropertyListParser.parse(fileData);
        } catch (Exception e) {
            throw new IOException(e);
        }

        byte[] payloadData = BinaryPropertyListWriter.writeToArray(auxiObject);

        Assert.assertEquals(payloadData.length,fileData.length);

        NSObject unarchiveObject;
        unarchiveObject = NSKeyedUnarchiver.unarchive(auxiObject); // this must be a NSUUID

        var u = (NSUUID)unarchiveObject;
        var a = u.getUuidBytes();
        HexDump.hexDump2(a);

        byte[] testData = new byte[] {(byte)0x9D,(byte)0x94,(byte)0x83,(byte)0x6C,(byte)0xDA,(byte)0x5F,(byte)0x49,(byte)0xCD,(byte)0xA6,(byte)0x0D,(byte)0x00,(byte)0x9A,(byte)0x26,(byte)0x89,(byte)0xCD,(byte)0xA2};

        var uuid3 = UUID.fromString("9d94836c-da5f-49cd-a60d-009a2689cda2");
        var u3 = new NSUUID(uuid3);
        Assert.assertEquals(u3.getUuidBytes(),testData);

        logger.info(" {}" ,unarchiveObject);


    }

}
