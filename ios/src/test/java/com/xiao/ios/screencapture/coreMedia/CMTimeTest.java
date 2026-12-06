package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.common.Constance;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static com.xiao.ios.screencapture.coreMedia.CMClock.NANO_SECOND_SCALE;

public class CMTimeTest {

    class TestStruct {
        public CMTime originalTime;
        public CMTime destinationScaleTime ;
        public double expectedTime;

        public TestStruct(CMTime originalTime, CMTime destinationScaleTime, double expectedTime) {
            this.originalTime = originalTime;
            this.destinationScaleTime = destinationScaleTime;
            this.expectedTime = expectedTime;
        }

    }

    private  CMTime time;

    private Map<String, TestStruct> testData = new HashMap<>();
    @BeforeMethod
    public void setUp() {

        TestStruct  data1 = new TestStruct(
                new CMTime(0, NANO_SECOND_SCALE),
                new CMTime(1, NANO_SECOND_SCALE * 2),
                0d
        );
        TestStruct  data2 = new TestStruct(
                new CMTime(100, NANO_SECOND_SCALE),
                new CMTime(1, NANO_SECOND_SCALE * 2),
                0xC8
        );

        TestStruct  data3 = new TestStruct(
                new CMTime(100, 1),
                new CMTime(1, 48000),
                0x493e00
        );

        testData.put("check zero valued CMTime works",data1);
        testData.put("doubling scale",data2);
        testData.put("smaller scale",data3);

        time = new CMTime(1000,500, Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED,6);


    }

    @Test
    public void TestScaleConversion() {
        for (Map.Entry<String, TestStruct> entry : testData.entrySet()) {
            var tc = entry.getValue();
            double actualTime = tc.originalTime.GetTimeForScale(tc.destinationScaleTime);
            Assert.assertEquals(actualTime,tc.expectedTime,entry.getKey());
        }

    }

    @Test
    public void TestSeconds() {
        Assert.assertEquals(2,time.Seconds());

    }

    @Test
    public void TestErrors() {
       byte[] buffer =  time.serialize();

    }

    @Test
    public void TestCodec() throws Exception {
        byte[] buffer =  time.serialize();
        var decodedTime = CMTime.NewCMTimeFromBytes(buffer);

        Assert.assertEquals(time.CMTimeValue,decodedTime.CMTimeValue);
        Assert.assertEquals(time.CMTimeScale,decodedTime.CMTimeScale);
        Assert.assertEquals(time.CMTimeEpoch,decodedTime.CMTimeEpoch);
        Assert.assertEquals(time.CMTimeFlags,decodedTime.CMTimeFlags);

    }

    @Test
    public void TestString() throws Exception {
         String s = time.toString();
//        expected := "CMTime{1000/500, flags:KCMTimeFlagsHasBeenRounded, epoch:6}"
        System.out.println(s);

    }



}
