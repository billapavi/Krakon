package com.example.krakon.analysis;

import java.math.BigDecimal;

/**
 * A fixed-width price zone defined by a half-open interval [start, end).
 *
 * ── Touch condition (any overlap) ──────────────────────────────────────────
 * Per spec:
 *   candle.high >= bucketStart  AND  candle.low < bucketEnd
 *
 * This is equivalent to: the candle's price range [low, high] overlaps [start, end).
 * Even a single-tick spike into the bucket counts as a touch.
 *
 * ── Dominant bucket ─────────────────────────────────────────────────────────
 * Candles are assigned to exactly ONE dominant bucket using their midpoint.
 * Use contains(price) with price = candle.midpoint() for this purpose.
 * BucketBuilder handles boundary clamping so no midpoint is ever unassigned.
 */
public record Bucket(
        int index,
        BigDecimal start,   // inclusive lower bound
        BigDecimal end      // exclusive upper bound (last bucket: effectively inclusive)
) {

    /** Human-readable range label, e.g. "410-420" or "410.5-420.5" */
    public String label() {
        return start.stripTrailingZeros().toPlainString()
                + "-"
                + end.stripTrailingZeros().toPlainString();
    }

    /**
     * Returns true if this candle physically touches (enters) this bucket.
     * Uses the spec-defined overlap rule: high >= start AND low < end.
     */
    public boolean touches(Candle candle) {
        return candle.high().compareTo(start) >= 0
                && candle.low().compareTo(end) < 0;
    }

    /**
     * Returns true if the price falls within [start, end).
     * Used to assign a candle's dominant bucket via its midpoint.
     * Note: edge clamping for out-of-range prices is handled by BucketBuilder.
     */
    public boolean contains(BigDecimal price) {
        return price.compareTo(start) >= 0 && price.compareTo(end) < 0;
    }
}
