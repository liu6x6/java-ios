package com.xiao.ios.screencapture;

import org.testng.annotations.Test;

public class QuicktimeServiceTest {

    @Test
    public void test1() throws Exception {

        var deviceId = "00008140-000C5C3C1EBB001C";
        var wavPath = "/Users/liuxiaolong/Desktop/wavFile.wav";
        var videoPath = "/Users/liuxiaolong/Desktop/video.h264";
        QuicktimeService quicktimeService = new QuicktimeService(deviceId);
        quicktimeService.startRecord(videoPath,wavPath);


    }
}
