package com.xiao.ios.screencapture.coreMedia;

public class CMSampleTimingInfo {

    private CMTime duration;
    private CMTime presentationTimeStamp;
    private CMTime decodeTimeStamp;

    public CMTime getDuration() {
        return duration;
    }

    public void setDuration(CMTime duration) {
        this.duration = duration;
    }

    public CMTime getPresentationTimeStamp() {
        return presentationTimeStamp;
    }

    public void setPresentationTimeStamp(CMTime presentationTimeStamp) {
        this.presentationTimeStamp = presentationTimeStamp;
    }

    public CMTime getDecodeTimeStamp() {
        return decodeTimeStamp;
    }

    public void setDecodeTimeStamp(CMTime decodeTimeStamp) {
        this.decodeTimeStamp = decodeTimeStamp;
    }

    public CMSampleTimingInfo(CMTime duration, CMTime PresentationTimeStamp, CMTime DecodeTimeStamp) {
        this.duration = duration;
        this.presentationTimeStamp = PresentationTimeStamp;
        this.decodeTimeStamp = DecodeTimeStamp;
    }

    @Override
    public String toString() {
        return "CMSampleTimingInfo{" +
                "Duration=" + duration +
                ", PresentationTimeStamp=" + presentationTimeStamp +
                ", DecodeTimeStamp=" + decodeTimeStamp +
                '}';
    }
}
