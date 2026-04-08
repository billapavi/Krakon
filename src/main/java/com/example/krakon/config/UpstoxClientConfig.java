package com.example.krakon.config;

import com.upstox.ApiClient;
import com.upstox.Configuration;
import com.upstox.auth.OAuth;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

@org.springframework.context.annotation.Configuration
public class UpstoxClientConfig {

    @Value("${upstox.access-token}")
    private String accessToken;

    @Value("${upstox.sandbox:false}")
    private boolean sandbox;

    @Bean
    public ApiClient upstoxApiClient() {
        ApiClient client = new ApiClient(sandbox);
        OAuth oauth = (OAuth) client.getAuthentication("OAUTH2");
        oauth.setAccessToken(accessToken);
        Configuration.setDefaultApiClient(client);
        return client;
    }
}
