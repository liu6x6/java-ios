package com.xiao.ios.common;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;

import java.util.function.Supplier;

public final class ConnectorHttpClients {
    private static volatile Supplier<CloseableHttpClient> supplier;

    private ConnectorHttpClients() {}

    public static Supplier<CloseableHttpClient> getSupplier() {
        return supplier;
    }

    public static void setSupplier(Supplier<CloseableHttpClient> supplier) {
        ConnectorHttpClients.supplier = supplier;
    }
}
