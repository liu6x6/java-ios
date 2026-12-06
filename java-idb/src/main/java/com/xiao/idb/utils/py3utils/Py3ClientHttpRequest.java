package com.xiao.idb.utils.py3utils;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.xiao.idb.utils.goUtils.TunnelInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;


// need start pymobiledevice3 as tunnal
// sudo pymobiledevice3 remote tunneld
public class Py3ClientHttpRequest {
    private static final Logger logger = LoggerFactory.getLogger(Py3ClientHttpRequest.class);

    public static TunnelInfo getInfo(String deviceUDID) throws IOException, InterruptedException {

        // Define the URL
        String url = "http://127.0.0.1:49151/";

        // Create the HttpClient
        HttpClient client = HttpClient.newHttpClient();

        // Create the HttpRequest
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        // Send the request and get the response
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // Check if the response is successful
        if (response.statusCode() == 200) {
            // Parse the JSON response
            Gson gson = new Gson();
            Type mapType = new TypeToken<Map<String, List<Map<String, Object>>>>() {}.getType();

            Map<String, List<Map<String, Object>>> parsedData = gson.fromJson(response.body(), mapType);
            Map<String, Object> info =  parsedData.get(deviceUDID).get(0);


            var tunnelInfo = new TunnelInfo();
            tunnelInfo.udid = deviceUDID;
            tunnelInfo.address =  (String) info.get("tunnel-address");
            tunnelInfo.rsdPort =  (int) Math.round((double)info.get("tunnel-port")) ;

            return tunnelInfo;

        } else {
            logger.error("Failed to fetch data. HTTP status code: " + response.statusCode());
        }
        return null;
    }
}
