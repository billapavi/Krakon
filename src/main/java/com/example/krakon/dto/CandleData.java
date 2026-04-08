package com.example.krakon.dto;

import java.util.List;

/**
 * Structured representation of a single OHLCV candle from Upstox.
 * Raw Upstox format: [timestamp, open, high, low, close, volume, oi]
 */
public record CandleData(
        String timestamp,
        double open,
        double high,
        double low,
        double close,
        long volume,
        double openInterest
) {
    public static CandleData from(List<Object> raw) {
        return new CandleData(
                String.valueOf(raw.get(0)),
                toDouble(raw.get(1)),
                toDouble(raw.get(2)),
                toDouble(raw.get(3)),
                toDouble(raw.get(4)),
                toLong(raw.get(5)),
                toDouble(raw.get(6))
        );
    }

    private static double toDouble(Object val) {
        return val instanceof Number n ? n.doubleValue() : 0.0;
    }

    private static long toLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }
}
