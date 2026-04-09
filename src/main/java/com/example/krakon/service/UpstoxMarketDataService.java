package com.example.krakon.service;

import com.example.krakon.dto.CandleData;
import com.upstox.ApiClient;
import com.upstox.ApiException;
import com.upstox.api.*;
import io.swagger.client.api.HistoryApi;
import io.swagger.client.api.MarketQuoteApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Service for fetching live and historical equity market data from Upstox.
 *
 * ApiClient is injected by Spring — guaranteed to carry the token from
 * application.properties (and any runtime updates via PUT /api/v1/token).
 */
@Slf4j
@Service
public class UpstoxMarketDataService {

    private static final String API_VERSION = "2.0";

    private final MarketQuoteApi marketQuoteApi;
    private final HistoryApi     historyApi;

    /**
     * Inject the Spring-managed ApiClient so the token from application.properties
     * is always used. Runtime token updates (PUT /api/v1/token) also propagate
     * automatically because they mutate the same bean instance.
     */
    public UpstoxMarketDataService(ApiClient upstoxApiClient) {
        this.marketQuoteApi = new MarketQuoteApi(upstoxApiClient);
        this.historyApi     = new HistoryApi(upstoxApiClient);
    }

    // ── Live quotes ────────────────────────────────────────────────────────────

    public Map<String, MarketQuoteSymbol> getFullQuote(String instrumentKeys) {
        try {
            return marketQuoteApi.getFullMarketQuote(instrumentKeys, API_VERSION).getData();
        } catch (ApiException e) {
            log.error("Full quote failed for {}: HTTP {}", instrumentKeys, e.getCode());
            throw upstoxError(e);
        }
    }

    public Map<String, MarketQuoteSymbolLtp> getLtp(String instrumentKeys) {
        try {
            return marketQuoteApi.ltp(instrumentKeys, API_VERSION).getData();
        } catch (ApiException e) {
            log.error("LTP failed for {}: HTTP {}", instrumentKeys, e.getCode());
            throw upstoxError(e);
        }
    }

    public Map<String, MarketQuoteOHLC> getOhlc(String instrumentKeys, String interval) {
        try {
            return marketQuoteApi.getMarketQuoteOHLC(instrumentKeys, interval, API_VERSION).getData();
        } catch (ApiException e) {
            log.error("OHLC failed for {}: HTTP {}", instrumentKeys, e.getCode());
            throw upstoxError(e);
        }
    }

    // ── Historical candles ─────────────────────────────────────────────────────

    public List<CandleData> getHistoricalCandles(String instrumentKey, String interval,
                                                  String fromDate, String toDate) {
        try {
            GetHistoricalCandleResponse response =
                    historyApi.getHistoricalCandleData1(instrumentKey, interval, toDate, fromDate, API_VERSION);
            return response.getData().getCandles().stream().map(CandleData::from).toList();
        } catch (ApiException e) {
            log.error("Historical candles failed for {}: HTTP {}", instrumentKey, e.getCode());
            throw upstoxError(e);
        }
    }

    public List<CandleData> getIntradayCandles(String instrumentKey, String interval) {
        try {
            GetIntraDayCandleResponse response =
                    historyApi.getIntraDayCandleData(instrumentKey, interval, API_VERSION);
            return response.getData().getCandles().stream().map(CandleData::from).toList();
        } catch (ApiException e) {
            log.error("Intraday candles failed for {}: HTTP {}", instrumentKey, e.getCode());
            throw upstoxError(e);
        }
    }

    // ── Error helper ───────────────────────────────────────────────────────────

    private static RuntimeException upstoxError(ApiException e) {
        if (e.getCode() == 401) {
            return new RuntimeException(
                "Upstox token expired (HTTP 401). " +
                "Update it without restarting: PUT /api/v1/token {\"accessToken\":\"<new_token>\"}", e);
        }
        return new RuntimeException("Upstox API error (HTTP " + e.getCode() + "): " + e.getMessage(), e);
    }
}
