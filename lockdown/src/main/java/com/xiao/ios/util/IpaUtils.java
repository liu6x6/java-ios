package com.xiao.ios.util;

import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.util.Enumeration;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class IpaUtils {

    private IpaUtils() { // Utility
    }

    public static byte[] extractFile(ZipFile ipaFile, String path) throws IOException {
        ZipEntry ze = ipaFile.getEntry(path);
        if(ze!=null) {
            return IOUtils.toByteArray(ipaFile.getInputStream(ze));
        }
        return new byte[0];
    }

    public static byte[] extractInfoPlist(ZipFile ipaFile) throws IOException {
        Enumeration<? extends ZipEntry> enumeration = ipaFile.entries();
        while(enumeration.hasMoreElements()) {
            ZipEntry entry = enumeration.nextElement();
            String[] a = entry.getName().split(Pattern.quote("/"));
            if((a.length==3) && "Info.plist".equals(a[2]) && "Payload".equals(a[0])) {
                return IOUtils.toByteArray(ipaFile.getInputStream(entry));
            }
        }

        return new byte[0];
    }
}
