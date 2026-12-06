package com.xiao.ios.usbmuxd.muxdMessage;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;
import com.dd.plist.PropertyListFormatException;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.usbmuxd.MuxdInfo;
import org.apache.commons.io.FileUtils;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.util.Arrays;

public class PairRecord {
    public byte[] DeviceCertificate;
    public byte[] EscrowBag;
    public byte[] HostCertificate;
    public String HostID;
    public byte[] HostPrivateKey;
    public byte[] RootCertificate;
    public byte[] RootPrivateKey;
    public String SystemBUID;
    public String WiFiMACAddress;

    public PairRecord() {
    }

    public PairRecord(NSDictionary dictionary) {
//        this.DeviceCertificate = dictionary.get("");
    }

    public static PairRecord readFromData(byte[] bytes) throws ParserConfigurationException, ParseException, SAXException, PropertyListFormatException, IOException {
        NSDictionary object = (NSDictionary) PropertyListParser.parse(bytes);
        PairRecord record = new PairRecord();
        record.DeviceCertificate = ((NSData) object.get("DeviceCertificate")).bytes();
        record.EscrowBag = ((NSData) object.get("EscrowBag")).bytes();
        record.HostCertificate = ((NSData) object.get("HostCertificate")).bytes();
        record.HostID = object.get("HostID").toJavaObject(String.class);
        record.HostPrivateKey = ((NSData) object.get("HostPrivateKey")).bytes();
        record.RootCertificate = ((NSData) object.get("RootCertificate")).bytes();
        record.RootPrivateKey = ((NSData) object.get("RootPrivateKey")).bytes();
        record.SystemBUID = (object.get("SystemBUID")).toJavaObject(String.class);
        record.WiFiMACAddress = (object.get("WiFiMACAddress")).toJavaObject(String.class);
        return record;
    }

    public static PairRecord readForDevice(String udid) throws Exception {
        String fileName = MuxdInfo.LockDownPath.getLockDownPath() + udid + ".plist";
        return readFromFile(fileName);
    }

//    public static String getLockDownFolder() {
//        String path = null;
//        if (SystemUtils.IS_OS_WINDOWS) {
//            path = MuxdInfo.LockDownPath.win;
//        }
//        else if (SystemUtils.IS_OS_LINUX || SystemUtils.IS_OS_MAC) {
//            path = MuxdInfo.LockDownPath.mac;
//        }
//        else if (SystemUtils.IS_OS_LINUX) {
//            path = MuxdInfo.LockDownPath.linux ;
//        }
//        return path;
//    }

    public static PairRecord readFromFile(String fileName) throws IOException, PropertyListFormatException, ParserConfigurationException, SAXException, ParseException {
        byte[] data = FileUtils.readFileToByteArray(new File(fileName));
        return readFromData(data);
    }

    @Override
    public String toString() {
        return "PairRecord{" +
                "DeviceCertificate=" + Arrays.toString(DeviceCertificate) +
                ", EscrowBag=" + Arrays.toString(EscrowBag) +
                ", HostCertificate=" + Arrays.toString(HostCertificate) +
                ", HostID='" + HostID + '\'' +
                ", HostPrivateKey=" + Arrays.toString(HostPrivateKey) +
                ", RootCertificate=" + Arrays.toString(RootCertificate) +
                ", RootPrivateKey=" + Arrays.toString(RootPrivateKey) +
                ", SystemBUID='" + SystemBUID + '\'' +
                ", WiFiMACAddress='" + WiFiMACAddress + '\'' +
                '}';
    }

}
