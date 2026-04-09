package com.example.krakon.config;

import com.upstox.ApiClient;
import com.upstox.Configuration;
import com.upstox.auth.OAuth;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/**
 * Configures the Upstox API client with an OAuth access token.
 *
 * Upstox tokens expire daily. Use the token update endpoint to refresh
 * without restarting the app:
 *   PUT /api/v1/token   { "accessToken": "<new_token>" }
 */
@Slf4j
@org.springframework.context.annotation.Configuration
public class UpstoxClientConfig {

    @Value("${upstox.access-token}")
    private String accessToken;

    @Value("${upstox.sandbox:false}")
    private boolean sandbox;

    @Bean
    public ApiClient upstoxApiClient() {
        ApiClient client = new ApiClient(sandbox);
        applyToken(client, accessToken);
        Configuration.setDefaultApiClient(client);
        log.info("Upstox API client initialized (sandbox={})", sandbox);
        return client;
    }

    /**
     * Update the access token on an existing client instance at runtime.
     * Called by TokenController — no restart needed.
     */
    public static void applyToken(ApiClient client, String token) {
        OAuth oauth = (OAuth) client.getAuthentication("OAUTH2");
        oauth.setAccessToken(token);
    }
}
