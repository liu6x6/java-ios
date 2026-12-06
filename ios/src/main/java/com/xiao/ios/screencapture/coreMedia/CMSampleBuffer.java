package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.common.Parserutil;
import com.xiao.ios.util.ByteArrayUtil;
import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.dict.IndexKeyDict;
import org.apache.commons.lang3.ArrayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import org.javatuples.Pair;

//CMSampleBuffer represents the CoreMedia class used to exchange AV SampleData and contains meta information like timestamps or
//optional FormatDescriptors
public class CMSampleBuffer {

    public CMTime outputPresentationTimestamp;
    public FormatDescriptor formatDescription;
    public boolean hasFormatDescription;
    public int numSamples;                           //nsmp  type CMItemCount = int
    public CMSampleTimingInfo[] sampleTimingInfoArray;        //stia
    public byte[] sampleData = new byte[0];
    public int[] sampleSizes = new int[0];
    public IndexKeyDict attachments;                  //satt
    public IndexKeyDict sary;                         //sary
    public int mediaType;

    private static Logger logger = LoggerFactory.getLogger(CMSampleBuffer.class);

//
    public CMSampleBuffer() { // Utility
    }

    public boolean hasSampleData() {
        return this.sampleData.length > 0 ;
    }

    public static CMSampleBuffer NewCMSampleBufferFromBytesAudio(byte[] data) throws QuickTimeException, NSNumberException, IOException, CMSampleBufferException {
        return NewCMSampleBufferFromBytes(data, Constance.MEDIA_TYPE_SOUND);
    }

    public static CMSampleBuffer NewCMSampleBufferFromBytesVideo(byte[] data) throws QuickTimeException, NSNumberException, IOException, CMSampleBufferException {
        return NewCMSampleBufferFromBytes(data,Constance.MEDIA_TYPE_VIDEO);
    }

    public static CMSampleBuffer NewCMSampleBufferFromBytes(byte[] data,int mediaType) throws QuickTimeException, NSNumberException, CMSampleBufferException, IOException {
        CMSampleBuffer cmSampleBuffer = new CMSampleBuffer();
        cmSampleBuffer.mediaType = mediaType;
        cmSampleBuffer.hasFormatDescription = false;

        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(data, Constance.SBUF);
        int length = pair.getValue0();
        byte[] remainingBytes = pair.getValue1();
        if (length > data.length) {
            logger.error("less data ({} bytes) in buffer than expected ({} bytes)",data.length,length);
        }

        while (remainingBytes.length > 0 ) {
            int type = ByteArrayUtil.readInt(remainingBytes,4);
            switch (type) {
                case Constance.OPTS:
                    byte[] res = ArrayUtils.subarray(remainingBytes,8,8 + 24);
                    CMTime cmTime = CMTime.NewCMTimeFromBytes(res);
                    cmSampleBuffer.outputPresentationTimestamp = cmTime;
                    remainingBytes = ByteArrayUtil.copyArrayToEnd(remainingBytes,32);
                    break;
                case  Constance.STIA:
                    Pair<CMSampleTimingInfo[],byte[]> pair1 = parseStia(remainingBytes);
                    cmSampleBuffer.sampleTimingInfoArray = pair1.getValue0();
                    remainingBytes = pair1.getValue1();
                    break;
                case Constance.SDAT:
                    Pair<Integer,byte[]>pair2 = Parserutil.ParseLengthAndMagic(remainingBytes,Constance.SDAT);
                    int length1 = pair2.getValue0();
                    remainingBytes = pair2.getValue1();

                    byte[] body = ArrayUtils.subarray(remainingBytes,0,length1 - 8);
                    cmSampleBuffer.sampleData = body;
                    remainingBytes = ByteArrayUtil.copyArrayToEnd(remainingBytes,length1 - 8 );
                    break;
                case Constance.NSMP: {
                    Pair<Integer, byte[]> pair3 = Parserutil.ParseLengthAndMagic(remainingBytes, Constance.NSMP);
                    int length2 = pair3.getValue0();
                    remainingBytes = pair3.getValue1();
                    if (length2 != 12){
                        logger.error("invalid length for nsmp {}, should be 12",length2);
                    }
                    int numSaples = ByteArrayUtil.readFirstInt(remainingBytes);
                    cmSampleBuffer.numSamples = numSaples;
                    remainingBytes = ArrayUtils.subarray(remainingBytes,4,remainingBytes.length);
                    break;
                }
                case Constance.SSIZ: {
                    Pair<int[],byte[]> pair3 = parseSampleSizeArray(remainingBytes);
                    cmSampleBuffer.sampleSizes = pair3.getValue0();
                    remainingBytes = pair3.getValue1();
                    break;
                }
                case Constance.FORMAT_DESCRIPTOR_MAGIC: {
                    cmSampleBuffer.hasFormatDescription = true;
                    int fdscLength = ByteArrayUtil.readFirstInt(remainingBytes);
                    byte[] d = ByteArrayUtil.copyArrayFromStart(remainingBytes,fdscLength);
                    FormatDescriptor formatDescriptor = FormatDescriptor.NewFormatDescriptorFromBytes(d);
                    cmSampleBuffer.formatDescription = formatDescriptor;
                    remainingBytes = ByteArrayUtil.copyArrayToEnd(remainingBytes,fdscLength);
                    break;
                }
                case Constance.SATT: {
                    int attachmentsLength = ByteArrayUtil.readFirstInt(remainingBytes);
                    byte[] data3 = ByteArrayUtil.copyArrayFromStart(remainingBytes,attachmentsLength);
                    IndexKeyDict dict = IndexKeyDict.NewIndexDictFromBytesWithCustomMarker(data3,Constance.SATT);
                    cmSampleBuffer.attachments = dict;
                    remainingBytes = ByteArrayUtil.copyArrayToEnd(remainingBytes,attachmentsLength);
                    break;
                }
                case Constance.SARY: {
                    int saryLength = ByteArrayUtil.readFirstInt(remainingBytes);
                    byte[] data4 = Arrays.copyOfRange(remainingBytes,8,saryLength);
                    IndexKeyDict dict2 =  IndexKeyDict.NewIndexDictFromBytes(data4);
                    cmSampleBuffer.sary = dict2;
                    remainingBytes = ByteArrayUtil.copyArrayToEnd(remainingBytes,saryLength);
                    break;
                }
                default:
                    logger.error("error could not parse data");
                    byte[] da = ArrayUtils.subarray(remainingBytes,4,8);
                    String unknownMagic = new String(da);
                    String errorMessage = "unknown magic " + unknownMagic;
                    logger.error("{}", errorMessage);
                    throw new CMSampleBufferException(errorMessage);
            }
        }

        return cmSampleBuffer;
    }


    public static Pair<CMSampleTimingInfo[],byte[]> parseStia(byte[] data) throws QuickTimeException {
        Pair<Integer,byte[]> pair= Parserutil.ParseLengthAndMagic(data, Constance.STIA);
        int stiaLength = pair.getValue0();
        stiaLength -= 8;
        int numEntries = stiaLength / Constance.CM_SAMPLE_TIMING_INFO_LENGTH;
        int modulus = stiaLength % Constance.CM_SAMPLE_TIMING_INFO_LENGTH;
        if (modulus != 0) {
            logger.error("error parsing stia, too many bytes: {}",modulus);
        }

        CMSampleTimingInfo[] result = new CMSampleTimingInfo[numEntries];

        data = ByteArrayUtil.copyArrayToEnd(data,8);

        for (int i = 0 ; i < numEntries; i++ ){
            int index = i * Constance.CM_SAMPLE_TIMING_INFO_LENGTH;
            byte[] d = ByteArrayUtil.copyArrayToEnd(data,index);
            CMTime duration = CMTime.NewCMTimeFromBytes(d);

            byte[] d1 = ByteArrayUtil.copyArrayToEnd(data,index + 24);
            CMTime presentationTimeStamp = CMTime.NewCMTimeFromBytes(d1);

            byte[] d2 = ByteArrayUtil.copyArrayToEnd(data,index + 24 * 2);
            CMTime decodeTimeStamp = CMTime.NewCMTimeFromBytes(d2);

            result[i] = new CMSampleTimingInfo(duration,presentationTimeStamp,decodeTimeStamp);
//            data = ByteArrayUtil.copyArrayToEnd(data,stiaLength);
        }

        byte[] end = ByteArrayUtil.copyArrayToEnd(data,stiaLength);

        return new Pair<>(result, end);
    }

    public static Pair<int[],byte[]> parseSampleSizeArray(byte[] data) {
       Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(data,Constance.SSIZ);
       int ssizLength = pair.getValue0();
        ssizLength -= 8;

        int numEntries = ssizLength / 4;
        int modulus = ssizLength % 4;
        int[] result = new int[numEntries];
        if (modulus != 0) {
            logger.error("error parsing samplesizearray, too many bytes: {}",modulus);
        }

        byte[] remainds = ByteArrayUtil.subArrayToEnd(data,8);
        for (int i = 0; i < numEntries; i ++) {
            int index = 4 * i;
            int res = ByteArrayUtil.readInt(remainds,index + 4 * i);
            remainds = ArrayUtils.subarray(remainds,index,remainds.length);
            result[i] = res;
        }
        byte[] r = ArrayUtils.subarray(remainds,ssizLength,remainds.length );
        return new Pair<>(result,r);
    }


    @Override
    public String toString() {

        var fdscString = "none";
        if (this.hasFormatDescription) {
            fdscString = formatDescription.toString();
        }

        var result = "";

        if (this.mediaType == Constance.MEDIA_TYPE_VIDEO) {
            result =  String.format("OutputPresentationTS:%s, NumSamples:%d, Nalus:%s, fdsc:%s, attach:%s, sary:%s, SampleTimingInfoArray:%s}"
                    ,outputPresentationTimestamp,numSamples, NaluTypeTable.getNaluDetails(sampleData),fdscString,attachments,sary,sampleTimingInfoArray[0]);

        } else {
            result = String.format("{OutputPresentationTS:%s, NumSamples:%d, SampleSize:%d, fdsc:%s}",
                    outputPresentationTimestamp, numSamples, sampleSizes[0], fdscString);
        }

        return  result;
    }
}
