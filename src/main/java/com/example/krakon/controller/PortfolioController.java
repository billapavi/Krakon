package com.example.krakon.controller;

import com.example.krakon.dto.PortfolioResponse;
import com.example.krakon.service.PortfolioService;
import jakarta.validation.constraints.DecimalMin;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/portfolio")
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioService portfolioService;

    @GetMapping
    public ResponseEntity<PortfolioResponse> getPortfolio(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(PortfolioResponse.from(portfolioService.getPortfolio(user.getUsername())));
    }

    @PostMapping("/deposit")
    public ResponseEntity<PortfolioResponse> deposit(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam @DecimalMin("0.01") BigDecimal amount) {

        return ResponseEntity.ok(PortfolioResponse.from(portfolioService.deposit(user.getUsername(), amount)));
    }
}
