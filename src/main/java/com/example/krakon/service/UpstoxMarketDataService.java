package com.example.krakon.service;

import com.example.krakon.dto.CandleData;
import com.upstox.ApiException;
import com.upstox.api.*;
import io.swagger.client.api.HistoryApi;
import io.swagger.client.api.MarketQuoteApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Service for fetching live and historical equity market data from Upstox.
 *
 * Instrument token format: "NSE_EQ|<ISIN>"  e.g. "NSE_EQ|INE669E01016"
 * You can look up instrument tokens in the Upstox instruments CSV or via the search API.
 *
 * Historical interval values: 1minute, 30minute, day, week, month
 * Intraday  interval values:  1minute, 30minute
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UpstoxMarketDataService {

    private static final String API_VERSION = "2.0";

    private final MarketQuoteApi marketQuoteApi = new MarketQuoteApi();
    private final HistoryApi historyApi = new HistoryApi();

    // -------------------------------------------------------------------------
    // Live quotes
    // -------------------------------------------------------------------------

    /**
     * Full market quote — includes LTP, OHLC, volume, depth, OI, circuit limits.
     *
     * @param instrumentKeys comma-separated instrument tokens, e.g. "NSE_EQ|INE669E01016,NSE_EQ|INE009A01021"
     * @return map of instrumentKey → MarketQuoteSymbol
     */
    public Map<String, MarketQuoteSymbol> getFullQuote(String instrumentKeys) {
        try {
            GetFullMarketQuoteResponse response = marketQuoteApi.getFullMarketQuote(instrumentKeys, API_VERSION);
            return response.getData();
        } catch (ApiException e) {
            log.error("Failed to fetch full market quote for {}: HTTP {} — {}", instrumentKeys, e.getCode(), e.getMessage());
            throw new RuntimeException("Upstox API error: " + e.getMessage(), e);
        }
    }

    /**
     * Last Traded Price (LTP) only — lightweight call for strategy signals.
     *
     * @param instrumentKeys comma-separated instrument tokens
     * @return map of instrumentKey → MarketQuoteSymbolLtp
     */
    public Map<String, MarketQuoteSymbolLtp> getLtp(String instrumentKeys) {
        try {
            GetMarketQuoteLastTradedPriceResponse response = marketQuoteApi.ltp(instrumentKeys, API_VERSION);
            return response.getData();
        } catch (ApiException e) {
            log.error("Failed to fetch LTP for {}: HTTP {} — {}", instrumentKeys, e.getCode(), e.getMessage());
            throw new RuntimeException("Upstox API error: " + e.getMessage(), e);
        }
    }

    /**
     * OHLC quote for a given interval.
     *
     * @param instrumentKeys comma-separated instrument tokens
     * @param interval       "1minute", "30minute", "day", "week", "month"
     * @return map of instrumentKey → MarketQuoteOHLC
     */
    public Map<String, MarketQuoteOHLC> getOhlc(String instrumentKeys, String interval) {
        try {
            GetMarketQuoteOHLCResponse response = marketQuoteApi.getMarketQuoteOHLC(instrumentKeys, interval, API_VERSION);
            return response.getData();
        } catch (ApiException e) {
            log.error("Failed to fetch OHLC for {}: HTTP {} — {}", instrumentKeys, e.getCode(), e.getMessage());
            throw new RuntimeException("Upstox API error: " + e.getMessage(), e);
        }
    }

    // -------------------------------------------------------------------------
    // Historical candles
    // -------------------------------------------------------------------------

    /**
     * Historical OHLCV candles for a date range.
     *
     * @param instrumentKey single instrument token, e.g. "NSE_EQ|INE669E01016"
     * @param interval      "1minute", "30minute", "day", "week", "month"
     * @param fromDate      "YYYY-MM-DD"
     * @param toDate        "YYYY-MM-DD"
     * @return list of structured candles with named fields
     */
    public List<CandleData> getHistoricalCandles(String instrumentKey, String interval,
                                                  String fromDate, String toDate) {
        try {
            GetHistoricalCandleResponse response =
                    historyApi.getHistoricalCandleData1(instrumentKey, interval, toDate, fromDate, API_VERSION);
            return response.getData().getCandles().stream()
                    .map(CandleData::from)
                    .toList();
        } catch (ApiException e) {
            log.error("Failed to fetch historical candles for {}: HTTP {} — {}", instrumentKey, e.getCode(), e.getMessage());
            throw new RuntimeException("Upstox API error: " + e.getMessage(), e);
        }
    }

    /**
     * Today's intraday OHLCV candles (resets at market open).
     *
     * @param instrumentKey single instrument token
     * @param interval      "1minute" or "30minute"
     * @return list of structured candles with named fields
     */
    public List<CandleData> getIntradayCandles(String instrumentKey, String interval) {
        try {
            GetIntraDayCandleResponse response =
                    historyApi.getIntraDayCandleData(instrumentKey, interval, API_VERSION);
            return response.getData().getCandles().stream()
                    .map(CandleData::from)
                    .toList();
        } catch (ApiException e) {
            log.error("Failed to fetch intraday candles for {}: HTTP {} — {}", instrumentKey, e.getCode(), e.getMessage());
            throw new RuntimeException("Upstox API error: " + e.getMessage(), e);
        }
    }
}
