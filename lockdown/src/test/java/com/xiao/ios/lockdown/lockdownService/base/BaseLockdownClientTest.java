package com.xiao.ios.lockdown.lockdownService.base;

import com.dd.plist.NSDictionary;
import com.dd.plist.NSNumber;
import com.xiao.ios.lockdown.LockdownClient;
import com.xiao.ios.lockdown.LockdownException;
import org.osgi.framework.Version;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


public class BaseLockdownClientTest {

    private LockdownClient lockdownClient;
    private BaseLockdownClient baseClient;

    @BeforeMethod
    public void setUp() {
        lockdownClient = mock(LockdownClient.class);
        baseClient = new BaseLockdownClient(lockdownClient) {};
    }

    @Test
    public void test_isResponseGood() {
        NSDictionary dictionary = new NSDictionary();
        boolean isGood = baseClient.isResponseGood(dictionary);
        Assert.assertFalse(isGood);

        NSNumber num = new NSNumber(1);
        dictionary.put("Status",num);

        isGood = baseClient.isResponseGood(dictionary);
        Assert.assertFalse(isGood);

        dictionary.put("Status",0);
        isGood = baseClient.isResponseGood(dictionary);
        Assert.assertTrue(isGood);
    }

    @Test
    public void test_isResponseComplete() {
        NSDictionary dictionary = new NSDictionary();
        boolean isComplete = baseClient.isResponseComplete(dictionary);
        Assert.assertFalse(isComplete);

        dictionary.put("Status",1);
        isComplete = baseClient.isResponseComplete(dictionary);
        Assert.assertFalse(isComplete);

        dictionary.put("Status","Complete");
        isComplete = baseClient.isResponseComplete(dictionary);
        Assert.assertTrue(isComplete);
    }

    @Test
    public void test_isOverThan() throws LockdownException {
        Version version = new Version(12,1,1);
        when(lockdownClient.getProductVersion()).thenReturn(version);

        boolean isOverThan12 = baseClient.isOverThan(new Version(12,0,0));
        Assert.assertTrue(isOverThan12);

        boolean isOverThan13 = baseClient.isOverThan(new Version(13,0,0));
        Assert.assertFalse(isOverThan13);
    }
}
