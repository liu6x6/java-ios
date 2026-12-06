package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.common.Constance;
import java.time.Duration;
import java.time.Instant;

// CMClock represents a monotonic Clock that will start counting when created
public class CMClock {
    public  long id;
    public  int timeScale;
    public  double factor;
    public  Instant startTime;

    //NanoSecondScale is the default system clock scale where 1/NanoSecondScale == 1 Nanosecond.
    public static final int NANO_SECOND_SCALE = 1000000000;

    public CMClock(long id, int timeScale, double factor, Instant startTime) {
        this.id = id;
        this.timeScale = timeScale;
        this.factor = factor;
        this.startTime = startTime;
    }

    //NewCMClockWithHostTime creates a new Clock with the given ID with a nanosecond scale.
    //Calls to GetTime will measure the time difference since the clock was created.
    public static CMClock NewCMClockWithHostTime(long ID) {
//        long timestamp = System.currentTimeMillis();
        return new CMClock(ID, NANO_SECOND_SCALE,1,Instant.now());
    }

    public static CMClock NewCMClockWithHostTime(long ID,int timeScale) {
//        long timestamp = System.nanoTime();
        double factor = (double) timeScale / NANO_SECOND_SCALE;
        return new CMClock(ID,timeScale,factor,Instant.now());
    }

    public CMTime getTime() {
        long timeElapsed = Duration.between(startTime, Instant.now()).toNanos();
        var temp = calcValue(timeElapsed);
        return new CMTime(temp, timeScale, Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED, 0);

//        long value = calcValue(System.nanoTime() - this.startTime);
//        return new CMTime(value,timeScale, Constance.KCM_TIME_FLAGS_HAS_BEEN_ROUNDED,0);
    }

    public long calcValue(long val) {
        if (NANO_SECOND_SCALE == this.timeScale) {
            return val;
        }
        return (long)this.factor * val;
    }



    public static double calculateSkew(CMTime start1, CMTime end1, CMTime start2, CMTime end2) {
        long timeDiffClock1 = end1.CMTimeValue - start1.CMTimeValue;
        long timeDiffClock2 = end2.CMTimeValue - start2.CMTimeValue;
        CMTime diffTime = new CMTime(timeDiffClock1,start1.CMTimeScale,0,0);
        double scaledDiff = diffTime.GetTimeForScale(start2);
        return start2.CMTimeScale * scaledDiff / timeDiffClock2;
    }
}
