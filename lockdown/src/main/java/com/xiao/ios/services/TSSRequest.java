package com.xiao.ios.services;

import com.dd.plist.NSData;
import com.dd.plist.NSDictionary;
import com.dd.plist.PropertyListFormatException;
import com.dd.plist.PropertyListParser;
import com.xiao.ios.common.ConnectorHttpClients;
import com.xiao.ios.exceptions.NoNetworkConnectionException;

import org.apache.hc.client5.http.classic.methods.HttpPost;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TSSRequest {
    private static final Logger logger = LoggerFactory.getLogger(TSSRequest.class);
    private static final String TSS_CONTROLLER_ACTION_URL = "http://gs.apple.com/TSS/controller?action=2";
    private static final String TSS_CLIENT_VERSION_STRING = "libauthinstall-973.0.1";
    public final NSDictionary request = new NSDictionary();

    public TSSRequest() {
        request.put("@HostPlatformInfo", "mac");
        request.put("@VersionInfo", TSS_CLIENT_VERSION_STRING);
        request.put("@UUID", UUID.randomUUID().toString().toUpperCase());
    }

    public NSData requestManifest() throws PropertyListFormatException, ParseException, ParserConfigurationException, SAXException, NoNetworkConnectionException {
        try (CloseableHttpClient httpClient = ConnectorHttpClients.getSupplier().get()) {

            HttpPost httpPost = new HttpPost(TSS_CONTROLLER_ACTION_URL);
            httpPost.addHeader("Cache-Control", "no-cache");
            httpPost.addHeader("Content-type", "text/xml; charset='utf-8'");
            httpPost.addHeader("User-Agent", "InetURL/1.0");
            httpPost.addHeader("Expect", "");


            HttpEntity httpEntity = new ByteArrayEntity(request.toXMLPropertyList().getBytes(StandardCharsets.UTF_8), ContentType.TEXT_XML);
            httpPost.setEntity(httpEntity);

            CloseableHttpResponse httpResponse = httpClient.execute(httpPost);

            if (httpResponse.getCode() == 200) {
                String responseBody = new String(httpResponse.getEntity().getContent().readAllBytes());
                logger.info("httpResponse = {}", responseBody);
                if (responseBody.contains("MESSAGE=SUCCESS")) {
                    logger.info("Response successfully received!");
                    String pattern = "^STATUS=[\\d*]&MESSAGE+=SUCCESS&REQUEST_STRING=(.*)$";
                    Pattern r = Pattern.compile(pattern, Pattern.MULTILINE | Pattern.DOTALL);
                    Matcher m = r.matcher(responseBody);
                    if (m.find()) {
                        NSDictionary responseObject = (NSDictionary) PropertyListParser.parse(m.group(1).getBytes());
                        return (NSData) responseObject.objectForKey("ApImg4Ticket");
                    }
                }
            }
            throw new NoNetworkConnectionException("Unable to request signature keys, please check your network connection!");
        } catch (Exception e) {
            logger.error("failed to get TSS: excption:",e);
            throw new NoNetworkConnectionException("No network connection!");
        }

    }
}
