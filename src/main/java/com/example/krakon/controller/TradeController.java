package com.example.krakon.controller;

import com.example.krakon.dto.TradeResponse;
import com.example.krakon.model.Trade;
import com.example.krakon.service.TradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trades")
@RequiredArgsConstructor
public class TradeController {

    private final TradeService tradeService;

    @GetMapping
    public ResponseEntity<List<TradeResponse>> getTrades(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(required = false) String symbol,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {

        List<Trade> trades;
        if (symbol != null) {
            trades = tradeService.getTradesByUserAndSymbol(user.getUsername(), symbol);
        } else if (from != null && to != null) {
            trades = tradeService.getTradesByUserInRange(user.getUsername(), from, to);
        } else {
            trades = tradeService.getTradesByUser(user.getUsername());
        }

        return ResponseEntity.ok(trades.stream().map(TradeResponse::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TradeResponse> getTrade(@PathVariable String id) {
        return ResponseEntity.ok(TradeResponse.from(tradeService.getTradeById(id)));
    }
}
