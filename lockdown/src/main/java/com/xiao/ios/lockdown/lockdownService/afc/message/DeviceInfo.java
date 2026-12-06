package com.xiao.ios.lockdown.lockdownService.afc.message;

public class DeviceInfo {
    public String model;
    public long fstotalbytes;
    public long fsfreebytes;
    public long fsblocksize;

    public DeviceInfo(String[] items) {
        if (items.length > 1 && (items[0].equals("Model"))) {
            model = items[1];
        }
        if (items.length > 3 && (items[2].equals("FSTotalBytes"))) {
            fstotalbytes = Long.parseLong(items[3]);
        }
        if (items.length > 5 && (items[4].equals("FSFreeBytes"))) {
            fsfreebytes = Long.parseLong(items[5]);
        }
        if (items.length > 7 && (items[6].equals("FSBlockSize"))) {
            fsblocksize = Long.parseLong(items[7]);
        }
    }

    @Override
    public String toString() {
        return "DeviceInfo{" +
                "Model='" + model + '\'' +
                ", FSTotalBytes=" + fstotalbytes +
                ", FSFreeBytes=" + fsfreebytes +
                ", FSBlockSize=" + fsblocksize +
                '}';
    }
}
