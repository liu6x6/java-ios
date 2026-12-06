package com.xiao.ios.screencapture.coreMedia;

import com.xiao.ios.screencapture.QuickTimeException;
import com.xiao.ios.screencapture.common.Constance;
import com.xiao.ios.screencapture.common.NSNumberException;
import com.xiao.ios.screencapture.common.Parserutil;
import com.xiao.ios.screencapture.dict.IndexKeyDict;
import com.xiao.ios.util.ByteArrayUtil;
import org.apache.commons.lang3.ArrayUtils;
import org.javatuples.Triplet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import struct.StructClass;
import struct.StructField;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.javatuples.Pair;

@StructClass
public class FormatDescriptor {

    static Logger logger = LoggerFactory.getLogger(FormatDescriptor.class);


    @StructField(order = 0)
    public	int MediaType;
    @StructField(order = 1)
    public	int VideoDimensionWidth ;
    @StructField(order = 2)
    public	int VideoDimensionHeight;
    @StructField(order = 3)
    public	int Codec;

    public IndexKeyDict Extensions;
    //PPS contains bytes of the Picture Parameter Set h264 NALu
    public byte[] PPS ;
    //SPS contains bytes of the Picture Parameter Set h264 NALu
    public byte[] SPS   ;
    public	AudioStreamBasicDescription audioStreamBasicDescription ;

    public FormatDescriptor(int mediaType,AudioStreamBasicDescription audioStreamBasicDescription) {
        this.MediaType = mediaType;
        this.audioStreamBasicDescription = audioStreamBasicDescription;
    }

    public static  FormatDescriptor createFormatDescriptor(byte[] bytes) throws QuickTimeException, IOException, NSNumberException {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(bytes, Constance.FORMAT_DESCRIPTOR_MAGIC);
        byte[] remainingBytes = pair.getValue1();

        Pair<Integer,byte[]> pair2 = parseMediaType(remainingBytes);
        int mediaType = pair2.getValue0();
        remainingBytes = pair2.getValue1();
        if (mediaType == Constance.MEDIA_TYPE_SOUND) {
            return parseSoundFdsc(remainingBytes);
        }
        return parseVideoFdsc(remainingBytes);
    }


    public FormatDescriptor(int mediaType,int videoDimensionHeight,int videoDimensionWidth,int codec, IndexKeyDict extensions, byte[] pps, byte[] sps){
        this.MediaType = mediaType;
        this.VideoDimensionWidth = videoDimensionWidth;
        this.VideoDimensionHeight = videoDimensionHeight;
        this.Codec = codec;
        this.PPS = pps;
        this.SPS = sps;
        this.Extensions = extensions;
    }

    public static FormatDescriptor NewFormatDescriptorFromBytes(byte[] bytes) throws QuickTimeException, IOException, NSNumberException {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(bytes,Constance.FORMAT_DESCRIPTOR_MAGIC);
        byte[] remainingBytes = pair.getValue1();
        Pair<Integer,byte[]> pair2 = parseMediaType(remainingBytes);
        int mediaType = pair2.getValue0();
        byte[] remainingBytes2 = pair2.getValue1();

        if (mediaType == Constance.MEDIA_TYPE_SOUND) {
            return parseSoundFdsc(remainingBytes2);
        }
        return parseVideoFdsc(remainingBytes2);
    }

    public static FormatDescriptor parseVideoFdsc(byte[] bytes) throws NSNumberException, QuickTimeException, IOException {
        Triplet<Integer,Integer,byte[]> triplet = parseVideoDimension(bytes);
        int videoDimensionWidth = triplet.getValue0();
        int videoDimensionHeight = triplet.getValue1();
        byte[] remainingBytes = triplet.getValue2();
        Pair<Integer,byte[]> pair = parseCodec(remainingBytes);
        int codec = pair.getValue0();
        byte[] remainingBytes1 = pair.getValue1();
        IndexKeyDict extension =  IndexKeyDict.NewIndexDictFromBytesWithCustomMarker(remainingBytes1,Constance.EXTENSION_MAGIC);

        Pair<byte[],byte[]> pair1 = extractPPS(extension);
        byte[] pps = pair1.getValue0();
        byte[] sps = pair1.getValue1();
        return new FormatDescriptor(Constance.MEDIA_TYPE_VIDEO,videoDimensionHeight,videoDimensionWidth,codec,extension,pps,sps);
    }

    public static FormatDescriptor parseSoundFdsc(byte[] remainingBytes) throws QuickTimeException, IOException {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(remainingBytes,Constance.AUDIO_STREAM_BASIC_DESCRIPTION_MAGIC);
        int length = pair.getValue0();
        logger.info("parseSoundFdsc length = {}", length);
        byte[] body = ArrayUtils.subarray(remainingBytes,8,length);
        var asdb = AudioStreamBasicDescription.NewAudioStreamBasicDescriptionFromBytes(body);
        return new FormatDescriptor(Constance.MEDIA_TYPE_SOUND,asdb);
    }

    public static Pair<byte[],byte[]> extractPPS(IndexKeyDict dict) {
        Object val = dict.getValue((short) 49);
        IndexKeyDict val1 = (IndexKeyDict)val;
        Object val2 = val1.getValue((short) 105);
        byte[] data = (byte[])val2;
        byte l = data[7];
        byte[] pps = ArrayUtils.subarray(data,8,8 + l);

        byte l2 = data[10+l];
        byte[] sps = ArrayUtils.subarray(data,11+l, 11 +l + l2);

        return new Pair<>(pps,sps);
    }

    public static Pair<Integer,byte[]> parseCodec(byte[] data) {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(data, Constance.CODEC_MAGIC);
        int l = pair.getValue0();
        if (l != 12) {
            logger.error("invalid length for media type: {}",l);
        }


        byte[] b1 = ArrayUtils.subarray(data,8,8+4);
        ByteBuffer buffer = ByteBuffer.wrap(b1);
        buffer.order(ByteOrder.LITTLE_ENDIAN);
        int code = buffer.getInt();

        byte[] body = ArrayUtils.subarray(data,l,data.length);
        return new Pair<>(code,body);
    }

    public static Triplet<Integer,Integer,byte[]> parseVideoDimension(byte[] data) {
        Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(data, Constance.VIDEO_DIMENSION_MAGIC);
        int length = pair.getValue0();
        if (length != 16) {
            logger.error("invalid length for video dimension: {}",length);
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(ByteOrder.LITTLE_ENDIAN);



//        byte[] a1 = ArrayUtils.subarray(data, 8, 8 + 4);
//        byte[] a2 = ArrayUtils.subarray(data, 12, 12 + 4);
//        ByteBuffer b1 = ByteBuffer.wrap(a1);
//        b1.order(ByteOrder.LITTLE_ENDIAN);
//        ByteBuffer b2 = ByteBuffer.wrap(a2);
//        b2.order(ByteOrder.LITTLE_ENDIAN);
//        byte[] body = ArrayUtils.subarray(data,length,data.length );


        double __ = buffer.getDouble(); // no need
        int with = buffer.getInt();
        int height = buffer.getInt();
        buffer.position(16);
        int remainingBytes = buffer.remaining();
        byte[] body = new byte[remainingBytes];
         buffer.get(body);

        return new Triplet<>(with,height,body);
    }

    public static Pair<Integer,byte[]> parseMediaType(byte[] data) {
       Pair<Integer,byte[]> pair = Parserutil.ParseLengthAndMagic(data, Constance.MEDIA_TYPE_MAGIC);
       int length = pair.getValue0();
        if (length != 12) {
            logger.error("invalid length for media type: {}",length);
        }

        int mediaType = ByteArrayUtil.readInt(data, 8);

        byte[] res = new byte[data.length - length];
        res = Arrays.copyOfRange(data,length,data.length) ;

        return new Pair<>(mediaType,res);

    }

    public String readableCodec(int codes) {
        if (codes == Constance.CODEC_AVC_1) {
            return  "AVC-1";
        }
        return "Unknown";
    }

    public String readableMediaType(int mediaType) {
        if (mediaType == Constance.MEDIA_TYPE_VIDEO) {
            return  "Video";
        }
        if (mediaType == Constance.MEDIA_TYPE_SOUND) {
            return  "Sound";
        }
        return  "Unknown";
    }

    @Override
    public String toString() {
        return "FormatDescriptor {" +  "\n" +
                "MediaType = " + MediaType +  ",\n" +
                " VideoDimensionWidth = " + VideoDimensionWidth +  ",\n" +
                " VideoDimensionHeight = " + VideoDimensionHeight +  ",\n" +
                " Codec = " + Codec +  ",\n" +
                " Extensions = " + Extensions +   ",\n" +
                " PPS = " + Arrays.toString(PPS) +  ",\n" +
                " SPS = " + Arrays.toString(SPS) +  ",\n" +
                " audioStreamBasicDescription = " + audioStreamBasicDescription +  "\n" +
                " }";
    }
}
