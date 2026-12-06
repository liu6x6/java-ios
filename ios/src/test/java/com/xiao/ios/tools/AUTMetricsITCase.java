package com.xiao.ios.tools;

import com.xiao.ios.remote.Entrance;
import com.xiao.ios.remote.RsdDevice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.Test;

import java.util.function.Consumer;

public class AUTMetricsITCase {
    private static final Logger logger = LoggerFactory.getLogger("AUTMatrixsITCase");
    @Test
    public void  test_fetchMatrixs() throws Exception {
        String udid = "00008101-000D6D2E2608001E";
        try {
            AUTMetrics t1 = new AUTMetrics(udid);
//            String bundleId = "com.mf.samplecode.UIKitCatalog";
//            String bundleId = "com.hp.hmc.UICatalog8INJ"; //14.3
            String bundleId = "com.hp.hmc.UICatalog8NI"; //15.11   14.8
//            String bundleId = "com.apple.mobilesafari";
            Consumer<AUTMetrics.AUTMetricsData> callback = matrixs -> {
                if(matrixs != null) {
                    logger.info("matrixs data:{}", matrixs.toString());
                } else {
                    logger.error("instrumentServer aborted abnormallu");
                }
            };
            if(t1.getMetrics(bundleId, callback)) {
                Thread.sleep(60 * 1000);
                t1.stopGetMetrics();
            }
        } catch (Exception e) {
            logger.error("init a AUTMatrixs with device {} failed: " + e, udid);
        }
    }


    @Test
    public void  test_fetchMatrixs_iOS17() throws Exception {
        String uuid = "00008110-00160D460A32801E";
        RsdDevice rsdDevice = new RsdDevice("", uuid);
        rsdDevice.tunnelAddress = "fde5:f1f0:4570::1";
        rsdDevice.tunnelPort = 52497;
        Entrance.updateDeviceManager(uuid, rsdDevice);

        try {
            AUTMetrics t1 = new AUTMetrics(uuid);
//            String bundleId = "com.mf.samplecode.UIKitCatalog";
//            String bundleId = "com.hp.hmc.UICatalog8INJ"; //14.3
//            String bundleId = "com.hp.hmc.UICatalog8NI"; //15.11   14.8
            String bundleId = "com.apple.mobilesafari";
            Consumer<AUTMetrics.AUTMetricsData> callback = matrixs -> {
                if(matrixs != null) {
                    logger.info("matrixs data:{}", matrixs.toString());
                } else {
                    logger.error("instrumentServer aborted abnormallu");
                }
            };
            if(t1.getMetrics(bundleId, callback)) {
                Thread.sleep(60 * 1000);
                t1.stopGetMetrics();
            }
        } catch (Exception e) {
            logger.error("init a AUTMatrixs with device {} failed: " + e, uuid);
        }


    }
}
