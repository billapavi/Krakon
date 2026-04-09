package com.example.krakon.analysis;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * A single OHLCV candlestick loaded from intraday data.
 *
 * BigDecimal is used for all prices to avoid floating-point precision errors
 * that accumulate over hundreds of comparisons (e.g. 410.0 != 409.9999999999).
 *
 * TODO (Upstox integration): This record maps directly to one entry in the
 *   candles array returned by:
 *   GET /v2/historical-candle/{instrumentKey}/{interval}/{toDate}/{fromDate}
 *   Each raw element is: [timestamp, open, high, low, close, volume, oi]
 *   See CandleData.from() in dto/ for the existing Upstox mapping.
 */
public record Candle(
        LocalDateTime datetime,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close,
        long volume
) {

    /**
     * Midpoint of the candle: (high + low) / 2.
     *
     * Used as the DOMINANT PRICE for bucket assignment instead of close price.
     * Rationale: the midpoint represents the geometric centre of the candle's
     * actual range, making it more stable than close when the candle spikes
     * briefly into an adjacent bucket but spends most of its body elsewhere.
     *
     * Example: a candle with low=418, high=422, close=419
     *   midpoint = 420.0 → bucket 420-430
     *   close    = 419.0 → bucket 410-420
     * Using midpoint avoids mis-classifying a mostly-420s candle as a 410s candle.
     */
    public BigDecimal midpoint() {
        return high.add(low).divide(new BigDecimal("2"), 4, RoundingMode.HALF_UP);
    }
}
