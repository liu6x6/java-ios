package com.xiao.ios.remote.goUtils;

import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class GoClientHttpRequest {

    private static final Logger logger = LoggerFactory.getLogger(GoClientHttpRequest.class);

    public static TunnelInfo getInfo(String deviceUDID) throws IOException, InterruptedException {

            // Define the URL
            String url = "http://localhost:60105/tunnel/"+deviceUDID;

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
                TunnelInfo tunnelInfo = gson.fromJson(response.body(), TunnelInfo.class);

                // Access the fields
                logger.info("Address: " + tunnelInfo.address);
                logger.info("RSD Port: " + tunnelInfo.rsdPort);
                logger.info("UDID: " + tunnelInfo.udid);
                logger.info("Userspace Tun: " + tunnelInfo.userspaceTun);
                logger.info("Userspace Tun Port: " + tunnelInfo.userspaceTunPort);
                return tunnelInfo;

            } else {
               logger.error("Failed to fetch data. HTTP status code: " + response.statusCode());
            }
            return null;
        }

}
