package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.Interfaces.CmSampleBufConsumer;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.util.ByteArrayUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

public class AVFileWriter implements CmSampleBufConsumer {

    private static Logger logger = LoggerFactory.getLogger(AVFileWriter.class);

    private Writer h264FileWriter;
    private Writer wavFileWriter;

    private File h264File;
    private File wavFile;

    public boolean isAudioOnly() {
        return audioOnly;
    }

    public void setAudioOnly(boolean audioOnly) {
        this.audioOnly = audioOnly;
    }

    private boolean audioOnly;

    //AVFileWriter writes nalus into a file using 0x00000001 as a separator (h264 ANNEX B) and raw pcm audio into a wav file
//Note that you will have to call WriteWavHeader() on the audiofile when you are done to write a wav header and get a valid file.
    public static byte[] startCode = {0, 0, 0, 1};


    public AVFileWriter(File h264File,File wavFile) {
        this.h264File = h264File;
        this.wavFile = wavFile;
    }

    public AVFileWriter(File wavFile) {
        this.wavFile = wavFile;
        audioOnly = true;
    }

    public AVFileWriter(Writer h264FileWriter,Writer wavFileWriter) {
        this.h264FileWriter = h264FileWriter;
        this.wavFileWriter = wavFileWriter;
    }

    public AVFileWriter(Writer wavFileWriter) {
        this.wavFileWriter = wavFileWriter;
        audioOnly = true;
    }

    /*
    Consume writes PPS and SPS as well as sample bufs into a annex b .h264 file and audio samples into a wav file
    Note that you will have to call WriteWavHeader() on the audio file when you are done to write a wav header
    and get a valid file.

     */

    public void consumeAudio(CMSampleBuffer buffer) throws IOException {
        if (!buffer.hasSampleData()) {
            logger.error("there is no sampleDate ");
            return;
        }
        String temp = new String(buffer.sampleData);
        wavFileWriter.write(temp.toCharArray());
    }

    public void consumeVideo(CMSampleBuffer buffer) throws IOException {
        if (buffer.hasFormatDescription) {
            writeNalu(buffer.formatDescription.PPS);
            writeNalu(buffer.formatDescription.SPS);
            if (!buffer.hasSampleData()) {
                return;
            }
            writeNalus(buffer.sampleData);
        }
    }

    public void writeNalus(byte[] bytes) throws IOException {
        var slice = bytes;
        while (slice.length > 0 ) {
            ByteBuffer bb = ByteBuffer.wrap(slice);
            bb.order(ByteOrder.BIG_ENDIAN);
            int length = bb.getInt();
            byte[] data = Arrays.copyOfRange(slice,4,length + 4);
            writeNalu(data);
            slice = ByteArrayUtil.copyArrayToEnd(slice,length+4);
        }

    }

    public void writeNalu(byte[] bytes) throws IOException {
        String temp = new String(startCode);
        h264FileWriter.write(temp.toCharArray());
        String temp2 = new String(bytes);
        h264FileWriter.write(temp2.toCharArray());

    }


    public void consume(CMSampleBuffer buffer) throws AVFileWriterException, IOException {
        if (buffer.mediaType == Constance.MEDIA_TYPE_SOUND) {
            consumeAudio(buffer);
        }
        if (audioOnly) {
            return;
        }

        consumeVideo(buffer);
    }

    public void stop() { // init method

    }

}
