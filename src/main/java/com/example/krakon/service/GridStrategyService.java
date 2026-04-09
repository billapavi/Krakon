package com.example.krakon.service;

import com.example.krakon.dto.CandleData;
import com.example.krakon.dto.GridLevelResult;
import com.example.krakon.dto.GridStrategyResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Grid strategy backtester.
 *
 * Algorithm:
 *  1. Fetch historical candles for the given instrument and date range.
 *  2. Determine the actual price range (min low → max high) from candle data.
 *  3. Floor/ceil the range to the nearest grid interval boundary.
 *  4. Walk through candles in chronological order; for each candle determine
 *     which grid level its close price falls into.
 *  5. Each time the close price moves into a *different* grid level (including
 *     the first candle), record one visit for that level (= one oscillation).
 *  6. Return per-level entry counts, candle counts, and summary totals.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GridStrategyService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final UpstoxMarketDataService marketDataService;

    /**
     * Run grid strategy oscillation analysis.
     *
     * @param instrumentKey  Upstox instrument token (e.g. "NSE_EQ|INE669E01016")
     * @param days           lookback window in calendar days from today
     * @param gridInterval   price width of each grid level (e.g. 5.0)
     * @param candleInterval Upstox candle interval: "day", "30minute", "1minute", etc.
     */
    public GridStrategyResponse analyze(String instrumentKey, int days,
                                        double gridInterval, String candleInterval) {
        LocalDate toDate   = LocalDate.now();
        LocalDate fromDate = toDate.minusDays(days);

        String from = fromDate.format(DATE_FMT);
        String to   = toDate.format(DATE_FMT);

        log.info("Grid analysis: instrument={} days={} interval={} candleInterval={} [{} → {}]",
                instrumentKey, days, gridInterval, candleInterval, from, to);

        List<CandleData> candles = marketDataService.getHistoricalCandles(
                instrumentKey, candleInterval, from, to);

        if (candles.isEmpty()) {
            throw new RuntimeException("No candle data returned for " + instrumentKey
                    + " between " + from + " and " + to);
        }

        // Sort chronologically (Upstox returns most-recent first)
        List<CandleData> sorted = candles.stream()
                .sorted(Comparator.comparing(CandleData::timestamp))
                .toList();

        // Actual price extremes from high/low of every candle
        double priceMin = sorted.stream().mapToDouble(CandleData::low).min().orElseThrow();
        double priceMax = sorted.stream().mapToDouble(CandleData::high).max().orElseThrow();

        // Snap grid boundaries to clean multiples of the interval
        double gridMin = Math.floor(priceMin / gridInterval) * gridInterval;
        double gridMax = Math.ceil(priceMax  / gridInterval) * gridInterval;
        int numLevels  = (int) Math.round((gridMax - gridMin) / gridInterval);

        int[] entryCount     = new int[numLevels];
        int[] candlesInLevel = new int[numLevels];

        int prevLevel = Integer.MIN_VALUE; // sentinel: no previous candle yet

        for (CandleData candle : sorted) {
            int level = levelFor(candle.close(), gridMin, gridInterval, numLevels);

            candlesInLevel[level]++;

            // Count a visit every time price enters a new level (including the first candle)
            if (level != prevLevel) {
                entryCount[level]++;
            }

            prevLevel = level;
        }

        // Build per-level results
        List<GridLevelResult> gridLevels = new ArrayList<>(numLevels);
        for (int i = 0; i < numLevels; i++) {
            double lower = gridMin + i * gridInterval;
            double upper = lower + gridInterval;
            gridLevels.add(new GridLevelResult(i, lower, upper, entryCount[i], candlesInLevel[i]));
        }

        int totalOscillations = 0;
        for (int c : entryCount) totalOscillations += c;

        return new GridStrategyResponse(
                instrumentKey, from, to, candleInterval,
                sorted.size(), priceMin, priceMax,
                gridMin, gridMax, gridInterval,
                numLevels, totalOscillations, gridLevels);
    }

    /** Maps a close price to a clamped grid level index. */
    private int levelFor(double price, double gridMin, double gridInterval, int numLevels) {
        int level = (int) Math.floor((price - gridMin) / gridInterval);
        return Math.max(0, Math.min(numLevels - 1, level));
    }
}
