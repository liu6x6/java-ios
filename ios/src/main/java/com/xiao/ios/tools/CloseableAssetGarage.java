package com.xiao.ios.tools;

import java.io.Closeable;
import java.io.IOException;
import java.util.ArrayList;

public class CloseableAssetGarage {

    private final ArrayList<Closeable> closeablesAssets = new ArrayList<>();

    public <T extends Closeable> T add(T closeableAsset) {
        closeablesAssets.add(closeableAsset);
        return closeableAsset;
    }

    public synchronized void closeAllAssets() {
        for (Closeable closeableAsset : closeablesAssets) {
            try {
                if (closeableAsset != null) {
                    closeableAsset.close();
                }
            } catch (IOException e) { // ignore
            }
        }
        closeablesAssets.clear();
    }
}
