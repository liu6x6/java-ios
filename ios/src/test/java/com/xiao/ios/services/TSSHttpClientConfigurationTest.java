package com.xiao.ios.services;

import com.dd.plist.NSDictionary;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.IosDeviceManager;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.testng.annotations.Test;
import org.mockito.ArgumentCaptor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.testng.Assert.assertEquals;

public class TSSHttpClientConfigurationTest {
    @Test
    public void usesTheClientConfiguredThroughIosDeviceManagerInTheLowerModule() throws Exception {
        IosDeviceManager manager = IosDeviceManager.shareInstance();
        var previous = manager.getConnectorHttpClientSupplier();
        CloseableHttpClient client = mock(CloseableHttpClient.class);
        CloseableHttpResponse response = mock(CloseableHttpResponse.class);
        when(response.getCode()).thenReturn(200);
        when(response.getEntity()).thenReturn(new StringEntity(
                "STATUS=0&MESSAGE=SUCCESS&REQUEST_STRING="
                        + "<plist version=\"1.0\"><dict><key>ApImg4Ticket</key><data>AQID</data></dict></plist>",
                ContentType.TEXT_XML));
        when(client.execute(any(HttpPost.class))).thenReturn(response);
        manager.setConnectorHttpClientSupplier(() -> client);
        try {
            TSSRequest request = new TSSRequest();
            request.request.put("Ap,ProductType", "\u6d4b\u8bd5\u8bbe\u5907");
            assertEquals(request.requestManifest().bytes(), new byte[]{1, 2, 3});
            ArgumentCaptor<HttpPost> post = ArgumentCaptor.forClass(HttpPost.class);
            verify(client).execute(post.capture());
            NSDictionary sent = (NSDictionary) PropertyListParser.parse(post.getValue().getEntity().getContent());
            assertEquals(sent, request.request);
            verify(client).close();
        } finally {
            manager.setConnectorHttpClientSupplier(previous);
        }
    }
}
