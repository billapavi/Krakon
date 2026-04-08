package com.example.krakon.controller;

import com.example.krakon.dto.CandleData;
import com.example.krakon.service.UpstoxMarketDataService;
import com.upstox.api.MarketQuoteOHLC;
import com.upstox.api.MarketQuoteSymbol;
import com.upstox.api.MarketQuoteSymbolLtp;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


/**
 * REST endpoints for fetching equity market data from Upstox.
 *
 * Instrument token format: NSE_EQ|<ISIN>
 * Example:  NSE_EQ|INE669E01016  (pass URL-encoded as NSE_EQ%7CINE669E01016, or use request param)
 */
@RestController
@RequestMapping("/api/v1/upstox/market-data")
@RequiredArgsConstructor
public class UpstoxMarketDataController {

    private final UpstoxMarketDataService upstoxMarketDataService;

    /**
     * Full quote — LTP, OHLC, volume, market depth, OI, circuit limits.
     *
     * GET /api/v1/upstox/market-data/quote?instruments=NSE_EQ|INE669E01016,NSE_EQ|INE009A01021
     */
    @GetMapping("/quote")
    public ResponseEntity<Map<String, MarketQuoteSymbol>> getFullQuote(
            @RequestParam String instruments) {
        return ResponseEntity.ok(upstoxMarketDataService.getFullQuote(instruments));
    }

    /**
     * Last Traded Price only — lightweight, ideal for polling strategies.
     *
     * GET /api/v1/upstox/market-data/ltp?instruments=NSE_EQ|INE669E01016
     */
    @GetMapping("/ltp")
    public ResponseEntity<Map<String, MarketQuoteSymbolLtp>> getLtp(
            @RequestParam String instruments) {
        return ResponseEntity.ok(upstoxMarketDataService.getLtp(instruments));
    }

    /**
     * OHLC quote for a given interval.
     *
     * GET /api/v1/upstox/market-data/ohlc?instruments=NSE_EQ|INE669E01016&interval=day
     * interval: 1minute | 30minute | day | week | month
     */
    @GetMapping("/ohlc")
    public ResponseEntity<Map<String, MarketQuoteOHLC>> getOhlc(
            @RequestParam String instruments,
            @RequestParam(defaultValue = "day") String interval) {
        return ResponseEntity.ok(upstoxMarketDataService.getOhlc(instruments, interval));
    }

    /**
     * Historical OHLCV candles for a date range.
     *
     * GET /api/v1/upstox/market-data/historical?instrument=NSE_EQ|INE669E01016&interval=day&from=2024-01-01&to=2024-03-31
     * interval: 1minute | 30minute | day | week | month
     */
    @GetMapping("/historical")
    public ResponseEntity<List<CandleData>> getHistoricalCandles(
            @RequestParam String instrument,
            @RequestParam(defaultValue = "day") String interval,
            @RequestParam String from,
            @RequestParam String to) {
        return ResponseEntity.ok(upstoxMarketDataService.getHistoricalCandles(instrument, interval, from, to));
    }

    /**
     * Today's intraday OHLCV candles.
     *
     * GET /api/v1/upstox/market-data/intraday?instrument=NSE_EQ|INE669E01016&interval=1minute
     * interval: 1minute | 30minute
     */
    @GetMapping("/intraday")
    public ResponseEntity<List<CandleData>> getIntradayCandles(
            @RequestParam String instrument,
            @RequestParam(defaultValue = "1minute") String interval) {
        return ResponseEntity.ok(upstoxMarketDataService.getIntradayCandles(instrument, interval));
    }
}
