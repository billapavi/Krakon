package com.example.krakon.dto;

import java.util.List;

/**
 * Full result of a grid strategy oscillation analysis.
 *
 * @param instrumentKey    Upstox instrument key (e.g. "NSE_EQ|INE669E01016")
 * @param fromDate         analysis start date (YYYY-MM-DD)
 * @param toDate           analysis end date (YYYY-MM-DD)
 * @param candleInterval   candle interval used ("day", "30minute", "1minute", etc.)
 * @param totalCandles     number of candles returned by the API
 * @param priceMin         actual lowest low price in the period
 * @param priceMax         actual highest high price in the period
 * @param gridMin          grid lower bound (floored to nearest interval)
 * @param gridMax          grid upper bound (ceiled to nearest interval)
 * @param gridInterval     size of each grid level
 * @param totalGridLevels  number of grid levels created
 * @param totalOscillations total number of level transitions (all entries summed)
 * @param gridLevels       per-level breakdown of entries and candle counts
 */
public record GridStrategyResponse(
        String instrumentKey,
        String fromDate,
        String toDate,
        String candleInterval,
        int totalCandles,
        double priceMin,
        double priceMax,
        double gridMin,
        double gridMax,
        double gridInterval,
        int totalGridLevels,
        int totalOscillations,
        List<GridLevelResult> gridLevels
) {}
