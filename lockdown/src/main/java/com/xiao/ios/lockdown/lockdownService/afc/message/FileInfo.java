package com.xiao.ios.lockdown.lockdownService.afc.message;

import java.util.Date;
import java.util.Map;

public class FileInfo {
    public  long size;
    public  int blocks;
    public  int nlink;
    public  String format;
    public  Date modifiedAt;
    public  Date createdAt;

    public String linkTarget;


    public FileInfo(Map<String,String> map) {
        this.size = Long.parseLong( map.get("st_size"));
        this.blocks = Integer.parseInt(map.get("st_blocks"));
        this.nlink = Integer.parseInt(map.get("st_nlink"));
        this.format = map.get("st_ifmt");

        long cTime = Long.parseLong(map.get("st_mtime"));
        this.modifiedAt =  new Date(cTime / 1000000);

        long mTime = Long.parseLong(map.get("st_birthtime"));
        createdAt = new Date(mTime / 1000000);

        linkTarget = map.get("LinkTarget");// only if S_IFLNK
    }

//    public FileInfo(String[] items) {
//        size = Long.parseLong(items[1]);
//        blocks = Integer.parseInt(items[3]);
//        nlink = Integer.parseInt(items[5]);
//        format = items[7];
//
//        String item9 = items[9];
//        if (item9.startsWith("/")){
//            System.out.println("item 9 is a path");
//            modifiedAt = new Date();
//            createdAt = new Date();
//        } else {
//            long cTime = Long.parseLong(items[9]);
//            modifiedAt = new Date(cTime / 1000000);
//            long mTime = Long.parseLong(items[11]);
//            createdAt = new Date(mTime / 1000000);
//        }
//
//
//    }

    public boolean isDir() {
        return this.format.equalsIgnoreCase("S_IFDIR");
    }

    public boolean isLink() {
        return this.format.equalsIgnoreCase("S_IFLNK");
    }


    @Override
    public String toString() {
        var linkPath = "";
        if (this.linkTarget !=null) {
            linkPath = " linkTarget = " + linkTarget  + ",\n";
        }
        return "FileInfo {" + ",\n" +
                " size = " + size + ",\n" +
                " blocks = " + blocks + ",\n" +
                " nlink = " + nlink + ",\n" +
                " format = " + format + ",\n" +
                " modifiedAt = " + modifiedAt + ",\n" +
                " createdAt = " + createdAt + ",\n" + linkPath +
                '}';
    }
}
