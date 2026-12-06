package com.xiao.ios.tools;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class IdeviceAddDocumentITCase {

    private static final Logger logger = LoggerFactory.getLogger("IdeviceAddDocumentTest");

    @Test
    public void  test_push_file() throws Exception {
        String udid = "00008120-001E1C1802C0C01E";
        String bundleId = "com.hp.alm.HP4M-Agent";
        String testFile = "/Users/isan/credentials.txt";
        IdeviceAddDocument addDocument = new IdeviceAddDocument(udid, bundleId);
        addDocument.pushFileToDocument(testFile);
        logger.info("done");
    }

    @Test
    public void  test_list_dir() throws Exception {
        String udid = "00008101-000D58161E03001E";
        String bundleId = "com.hp.alm.HP4M-Agent";
        IdeviceAddDocument addDocument = new IdeviceAddDocument(udid, bundleId);
        List<String>  list = addDocument.listDocument();
        for (String f : list) {
            logger.error("f = {}",f);
        }

    }

    @Test
    public void  test_tree() throws Exception {
        String udid = "00008140-000C5C3C1EBB001C";
        String bundleId = "com.hp.alm.HP4M-Agent";
        IdeviceAddDocument addDocument = new IdeviceAddDocument(udid, bundleId);
        String  tree = addDocument.tree();
        logger.info("\n{}",tree);


    }


    @Test
    public void  test_pull_file() throws Exception {
        String udid = "00008120-001E1C1802C0C01E";
        String bundleId = "com.hp.alm.HP4M-Agent";
//        String bundleId = "com.mf.HybridTesting2";
        String testFile = "MCLogs/2024-10-27";
        IdeviceAddDocument addDocument = new IdeviceAddDocument(udid, bundleId);
        byte[] f = addDocument.pullFileFromDocument(testFile);
        String filePath = "/Users/isan/output.log";

        try {
            // Using FileOutputStream
            writeUsingFileOutputStream(f, filePath);
            System.out.println("File written successfully.");
        } catch (IOException e) {
            System.out.println("An error occurred: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Test
    public void  test_pull_file_iOS17() throws Exception {
        String uuid = "00008110-00160D460A32801E";
        RsdDevice rsdDevice = new RsdDevice("", uuid);
        rsdDevice.tunnelAddress = "fd2d:ad9:742e::1";
        rsdDevice.tunnelPort = 57882;
        Entrance.updateDeviceManager(uuid, rsdDevice);

        String bundleId = "com.hp.alm.HP4M-Agent";
//        String bundleId = "com.mf.HybridTesting2";
        String testFile = "MCLogs/2024-11-05";
        IdeviceAddDocument addDocument = new IdeviceAddDocument(uuid, bundleId);
        byte[] f = addDocument.pullFileFromDocument(testFile);
        String filePath = "/Users/isan/2024-11-05.log";

        try {
            // Using FileOutputStream
            writeUsingFileOutputStream(f, filePath);
            System.out.println("File written successfully.");
        } catch (IOException e) {
            System.out.println("An error occurred: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void writeUsingFileOutputStream(byte[] data, String filePath) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            fos.write(data);
        }
    }
}
