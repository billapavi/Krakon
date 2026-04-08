package com.example.krakon.controller;

import com.example.krakon.model.MarketData;
import com.example.krakon.model.enums.AssetType;
import com.example.krakon.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/market-data")
@RequiredArgsConstructor
public class MarketDataController {

    private final MarketDataService marketDataService;

    @GetMapping
    public ResponseEntity<List<MarketData>> getAll() {
        return ResponseEntity.ok(marketDataService.getAll());
    }

    @GetMapping("/{symbol}")
    public ResponseEntity<MarketData> getLatestPrice(@PathVariable String symbol) {
        return ResponseEntity.ok(marketDataService.getLatestPrice(symbol.toUpperCase()));
    }

    @GetMapping("/type/{assetType}")
    public ResponseEntity<List<MarketData>> getByAssetType(@PathVariable AssetType assetType) {
        return ResponseEntity.ok(marketDataService.getByAssetType(assetType));
    }
}
