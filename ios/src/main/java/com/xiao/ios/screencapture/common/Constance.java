package com.xiao.ios.screencapture.common;


// put all of the constance here will be better?
public interface Constance {
    //CMTime
    int KCM_TIME_FLAGS_VALID = 0x0;  //uint32
    int KCM_TIME_FLAGS_HAS_BEEN_ROUNDED = 0x1;
    int KCM_TIME_FLAGS_POSITIVE_INFINITY = 0x2;
    int KCM_TIME_FLAGS_NEGATIVE_INFINITY = 0x4;
    int KCM_TIME_FLAGS_INDEFINITE = 0x8;
    int KCM_TIME_FLAGS_IMPLIED_VALUE_FLAGS_MASK = KCM_TIME_FLAGS_POSITIVE_INFINITY | KCM_TIME_FLAGS_NEGATIVE_INFINITY | KCM_TIME_FLAGS_INDEFINITE;
    int CM_TIME_LENGTH_IN_BYTES = 24;

    //
    int KEY_VALUE_PAIR_MAGIC = 0x6B657976; //keyv - vyek
    int STRING_KEY = 0x7374726B; //strk - krts
    int INT_KEY = 0x6964786B; //idxk - kxdi
    int BOOLEAN_VALUE_MAGIC = 0x62756C76; //bulv - vlub
    int DICTIONARY_MAGIC = 0x64696374; //dict - tcid
    int DATA_VALUE_MAGIC = 0x64617476; //datv - vtad
    int STRING_VALUE_MAGIC = 0x73747276; //strv - vrts

    // CMSampleBuffer
    int SBUF = 0x73627566; //the cmsamplebuf and only content of feed asyns
    int OPTS = 0x6F707473; //output presentation timestamp?
    int STIA = 0x73746961; //sampleTimingInfoArray
    int SDAT = 0x73646174; //the nalu
    int SATT = 0x73617474; //indexkey dict with only number values, CMSampleBufferGetSampleAttachmentsArray
    int SARY = 0x73617279; //some dict with index and one boolean
    int SSIZ = 0x7373697A; //samplesize in bytes, size of what is contained in sdat, sample size array i think
    int NSMP = 0x6E736D70; //numsample so you know how many things are in the arrays

    int CM_SAMPLE_TIMING_INFO_LENGTH = 3 * CM_TIME_LENGTH_IN_BYTES;

    static int FORMAT_DESCRIPTOR_MAGIC = 0x66647363; //fdsc - csdf
    static int MEDIA_TYPE_VIDEO = 0x76696465; //vide - ediv
    static int MEDIA_TYPE_SOUND = 0x736F756E; //nuos - soun
    static int MEDIA_TYPE_MAGIC = 0x6D646961; //mdia - aidm
    static int VIDEO_DIMENSION_MAGIC = 0x7664696D; //vdim - midv
    static int CODEC_MAGIC = 0x636F6463; //codc - cdoc
    static int CODEC_AVC_1 = 0x61766331; //avc1 - 1cva
    static int EXTENSION_MAGIC = 0x6578746E; //extn - ntxe
    static int AUDIO_STREAM_BASIC_DESCRIPTION_MAGIC = 0x61736264; //asdb - dbsa

    // packet
    int PING_PACKET_MAGIC = 0x70696E67;
    int PING_LENGTH = 16;
    long PING_HEADER = 0x0000000100000000L;

    int ASYN_PACKET_MAGIC = 0x6173796E;
    int FEED = 0x66656564; //These contain CMSampleBufs which contain raw h264 Nalus
    int TJMP = 0x746A6D70;
    int SRAT = 0x73726174; //CMTimebaseSetRateAndAnchorTime https://developer.apple.com/documentation/coremedia/cmtimebase?language=objc
    int SPRP = 0x73707270; // Set Property
    int TBAS = 0x74626173; //TimeBase https://developer.apple.com/library/archive/qa/qa1643/_index.html
    int RELS = 0x72656C73;
    int HPD1 = 0x68706431; //hpd1 - 1dph | For specifying/requesting the video format
    int HPA1 = 0x68706131; //hpa1 - 1aph | For specifying/requesting the audio format
    int NEED = 0x6E656564; //need - deen
    int EAT = 0x65617421; //contains audio sbufs
    int HPD0 = 0x68706430;
    int HPA0 = 0x68706130;

    long EMPTY_CF_TYPE = 1;

    // sync.go
    int SYNC_PACKET_MAGIC = 0x73796E63;
    int REPLY_PACKET_MAGIC = 0x72706C79;
    int TIME  = 0x74696D65;
    int CWPA  = 0x63777061;
    int AFMT  = 0x61666D74;
    int CVRP  = 0x63767270;
    int CLOK  = 0x636C6F6B;
    int OG    = 0x676F2120;
    int SKEW  = 0x736B6577;
    int STOP  = 0x73746F70;

    interface PacketType {
        int AFMT  = 0x61666D74;
        int SKEW  = 0x736B6577;
        int STOP  = 0x73746F70;
    }

    interface AsyncPacketType {
        int FEED = 0x66656564; //These contain CMSampleBufs which contain raw h264 Nalus
        int TJMP = 0x746A6D70;
        int SRAT = 0x73726174; //CMTimebaseSetRateAndAnchorTime https://developer.apple.com/documentation/coremedia/cmtimebase?language=objc
        int SPRP = 0x73707270; // Set Property
        int TBAS = 0x74626173; //TimeBase https://developer.apple.com/library/archive/qa/qa1643/_index.html
        int RELS = 0x72656C73;
        int HPD1 = 0x68706431; //hpd1 - 1dph | For specifying/requesting the video format
        int HPA1 = 0x68706131; //hpa1 - 1aph | For specifying/requesting the audio format
        int NEED = 0x6E656564; //need - deen
        int EAT = 0x65617421; //contains audio sbufs
        int HPD0 = 0x68706430;
        int HPA0 = 0x68706130;
    }

}
