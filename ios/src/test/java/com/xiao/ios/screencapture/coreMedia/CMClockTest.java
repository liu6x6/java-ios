package com.xiao.ios.screencapture.coreMedia;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

public class CMClockTest {


    public class TestData {
        public CMTime startTimeClock1;
        public CMTime startTimeClock2;
        public CMTime endTimeClock1;
        public CMTime endTimeClock2;
        public double expectedValue;

        public TestData(CMTime startTimeClock1,CMTime endTimeClock1,CMTime startTimeClock2,CMTime endTimeClock2,Double expectedValue) {
            this.startTimeClock1 = startTimeClock1;
            this.startTimeClock2 = startTimeClock2;
            this.endTimeClock1 = endTimeClock1;
            this.endTimeClock2 = endTimeClock2;
            this.expectedValue = expectedValue;
        }

    }

    private Map<String,TestData> testDataMap = new HashMap<>();
    @BeforeMethod
    public void setUp() {
        TestData data1 = new TestData(
                new CMTime(0,48000),
                new CMTime(1,48000),
                new CMTime(0,48000),
                new CMTime(1,48000),
                48000.0d);

        TestData data2 = new TestData(
                new CMTime(0,48000),
                new CMTime(2,48000),
                new CMTime(0,48000),
                new CMTime(1,48000),
                96000.0d);

        TestData data3 = new TestData(
                new CMTime(0,48000),
                new CMTime(2000,48000),
                new CMTime(0,48000),
                new CMTime(2001,48000),
                47976.011994003d);

        TestData data4 = new TestData(
                new CMTime(0, CMClock.NANO_SECOND_SCALE),
                new CMTime(20833 * 5,CMClock.NANO_SECOND_SCALE),
                new CMTime(0,48000),
                new CMTime(5,48000),
                47999.232d);

        TestData data5 = new TestData(
                new CMTime(0,CMClock.NANO_SECOND_SCALE),
                new CMTime(20833 * 5001,CMClock.NANO_SECOND_SCALE),
                new CMTime(0,48000),
                new CMTime(5000,48000),
                48008.8318464d);


        testDataMap.put("check simple case, no skew", data1);
        testDataMap.put("check simple case, positive skew", data2);
        testDataMap.put("check simple case, negative skew", data3);
        testDataMap.put("check different scales, negative skew", data4);
        testDataMap.put("check different scales, positive skew", data5);


    }

    @Test
    public void TestCalculateSkew() throws Exception {

        for (Map.Entry<String, TestData> entry : testDataMap.entrySet()) {
            var tc = entry.getValue();
            double calculatedSkew = CMClock.calculateSkew(tc.startTimeClock1,tc.endTimeClock1,tc.startTimeClock2,tc.endTimeClock2);
            Assert.assertEquals(calculatedSkew,tc.expectedValue);
        }


    }

    @Test
    public void TestCMClock_GetTime() {
       var cmclock =  CMClock.NewCMClockWithHostTime(5);
        Assert.assertEquals(CMClock.NANO_SECOND_SCALE, cmclock.timeScale);

        var cmclock1 =  CMClock.NewCMClockWithHostTime(0,1);
        Assert.assertEquals(0, cmclock1.getTime().CMTimeValue);

        var t1 = cmclock.getTime();
        var t2 = cmclock.getTime();
        Assert.assertEquals(t1.CMTimeScale, t2.CMTimeScale);

        Assert.assertTrue(t1.CMTimeValue < t2.CMTimeValue);

    }



}
