package com.example.krakon.controller;

import com.upstox.ApiClient;
import com.example.krakon.config.UpstoxClientConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Updates the Upstox OAuth token at runtime — no app restart needed.
 *
 * Upstox tokens expire daily. Get a fresh one from:
 *   https://account.upstox.com/developer/apps  →  your app  →  Get Token
 *
 * Then call:
 *   curl -u trader1:password -X PUT http://localhost:8080/api/v1/token \
 *        -H "Content-Type: application/json" \
 *        -d '{"accessToken":"<paste_new_token_here>"}'
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/token")
@RequiredArgsConstructor
public class TokenController {

    private final ApiClient upstoxApiClient;

    /**
     * Replace the current Upstox access token.
     *
     * Body: { "accessToken": "eyJ..." }
     */
    @PutMapping
    public ResponseEntity<Map<String, String>> updateToken(
            @RequestBody Map<String, String> body) {

        String newToken = body.get("accessToken");

        if (newToken == null || newToken.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "accessToken field is required and must not be blank"));
        }

        UpstoxClientConfig.applyToken(upstoxApiClient, newToken.trim());

        log.info("Upstox access token updated at {}", LocalDateTime.now());

        return ResponseEntity.ok(Map.of(
                "status",  "updated",
                "message", "Upstox token replaced successfully. New token is active immediately.",
                "updatedAt", LocalDateTime.now().toString()
        ));
    }
}
