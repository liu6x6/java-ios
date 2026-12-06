package com.xiao.ios.screencapture.common;

import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

public class NSNumberTest {

    private byte[] typeSix = {0x06, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte)0x9E, (byte)0x40};
    private byte[]  typeFive = {0x05, 0x2E, 0, 0, 0};
    private byte[]  typeFour =  {0x04, 0x05, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
    private byte[]  typeThree =  {0x03, 0x1E, 00, 00, 00};

    private float typeSixDecoded  = 1920f; //float64
    private int typeFiveDecoded  = 46; //uint32
    private int typeFourDecoded  = 5; //uint64
    private int typeThreeDecoded  = 30; //uint32
    @BeforeMethod
    public void setup() {

    }

    @Test(expectedExceptions = NSNumberException.class)
    public void test_Error() throws Exception{
        byte[] broken = Arrays.copyOf(typeSix,typeSix.length);
        broken[0] = (byte) 3;
        NSNumber bad = NSNumber.NewNSNumber(broken);
        // should  catch a exception
//        Assert.expectThrows(NSNumberException.class);

        byte[] broken1 = Arrays.copyOf(typeThree,typeThree.length);
        broken1[0] = (byte) 6;
        NSNumber bad1 = NSNumber.NewNSNumber(broken1);


        broken1[0] = (byte) 4;
        NSNumber bad2 = NSNumber.NewNSNumber(broken1);

        broken1[0] = (byte) 56;
        NSNumber bad3 = NSNumber.NewNSNumber(broken1);

        byte[] broken2 = Arrays.copyOf(typeFive,typeFive.length);
        broken2[0] = (byte) 134;
        NSNumber bad4 = NSNumber.NewNSNumber(broken2);

    }

    @Test
    public void test_numberValue() throws Exception {

        double valu1 = 1920d;
        ByteBuffer b1 =  ByteBuffer.allocate(8);
        b1.order(ByteOrder.BIG_ENDIAN);
        b1.putDouble(valu1);

        byte[] bytesf = b1.array();
        ByteBuffer byteBuffert = ByteBuffer.wrap(bytesf);
        var a = byteBuffert.getDouble();

        var float64Num = NSNumber.NewNSNumber(typeSix);

        Assert.assertEquals((float) float64Num.getDoubleValue(),typeSixDecoded);

        var uint32Num = NSNumber.NewNSNumber(typeFive);
        Assert.assertEquals( typeFiveDecoded, uint32Num.getIntValue());


       var uint64Num = NSNumber.NewNSNumber(typeFour);
        Assert.assertEquals(typeFourDecoded, uint64Num.getLongValue());


        var uint32Num1 = NSNumber.NewNSNumber(typeThree);
        Assert.assertEquals( typeThreeDecoded, uint32Num1.getIntValue());

    }

    @Test
    public void test_encoding() throws Exception {

        var float64Num =  NSNumber.NewNSNumber(typeSix);
        Assert.assertEquals( 1920.0d, float64Num.getDoubleValue());


        var uint32Num = NSNumber.NewNSNumber(typeFive);
        Assert.assertEquals( typeFiveDecoded, uint32Num.getIntValue());


        var uint64Num = NSNumber.NewNSNumber(typeFour);
        Assert.assertEquals( typeFourDecoded, uint64Num.getLongValue());

        uint32Num  = NSNumber.NewNSNumber(typeThree);

        Assert.assertEquals( typeThreeDecoded, uint32Num.getIntValue());

    }
}
