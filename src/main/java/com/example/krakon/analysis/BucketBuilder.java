package com.example.krakon.analysis;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates an ordered list of evenly-spaced price buckets that cover a price range.
 *
 * ── Boundary alignment ─────────────────────────────────────────────────────
 * The grid always starts at the largest multiple of bucketSize that is ≤ minPrice.
 * This produces clean, round bucket labels regardless of where the actual min is.
 *
 * Example with minPrice=412.5, bucketSize=10:
 *   gridStart = floor(412.5 / 10) * 10 = 410
 *   Buckets: 410-420, 420-430, …
 *
 * ── Dominant-bucket lookup ─────────────────────────────────────────────────
 * findBucketIndex() maps any price to the correct bucket index with clamping,
 * so out-of-range midpoints (e.g. from spike candles) never throw AIOOBE.
 */
public class BucketBuilder {

    /**
     * Build buckets covering [floor(minPrice, size), maxPrice].
     *
     * @param minPrice   lowest low from candle data (used to set the grid start)
     * @param maxPrice   highest high from candle data (upper boundary)
     * @param bucketSize width of each bucket in price points (must be > 0)
     * @return list of Bucket objects in ascending price order
     * @throws IllegalArgumentException if bucketSize ≤ 0 or minPrice ≥ maxPrice
     */
    public List<Bucket> build(BigDecimal minPrice, BigDecimal maxPrice, BigDecimal bucketSize) {
        if (bucketSize.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "bucketSize must be > 0, got: " + bucketSize.toPlainString());
        }
        if (minPrice.compareTo(maxPrice) >= 0) {
            throw new IllegalArgumentException(
                    "minPrice (" + minPrice + ") must be < maxPrice (" + maxPrice + ")");
        }

        // Floor start to nearest multiple of bucketSize that is ≤ minPrice
        BigDecimal gridStart = floorTo(minPrice, bucketSize);

        List<Bucket> buckets = new ArrayList<>();
        BigDecimal current = gridStart;
        int index = 0;

        // Keep adding buckets until the grid covers maxPrice
        while (current.compareTo(maxPrice) < 0) {
            BigDecimal next = current.add(bucketSize);
            buckets.add(new Bucket(index++, current, next));
            current = next;
        }

        // Edge case: if minPrice and maxPrice are in the same bucket
        if (buckets.isEmpty()) {
            buckets.add(new Bucket(0, gridStart, gridStart.add(bucketSize)));
        }

        return buckets;
    }

    /**
     * Map a price to the index of the bucket that contains it.
     *
     * Uses integer arithmetic for speed, then clamps to [0, size-1] so that
     * prices exactly at gridMax (or above due to rounding) land in the last bucket,
     * and prices below gridStart land in the first bucket.
     *
     * @param price   the price to classify (typically candle.midpoint())
     * @param buckets the bucket list produced by build()
     * @return zero-based bucket index, clamped
     */
    public int findBucketIndex(BigDecimal price, List<Bucket> buckets) {
        if (buckets.isEmpty()) return 0;

        BigDecimal gridStart = buckets.get(0).start();

        // Derive bucket width from the first bucket's own bounds
        BigDecimal bucketSize = buckets.size() > 1
                ? buckets.get(1).start().subtract(buckets.get(0).start())
                : buckets.get(0).end().subtract(buckets.get(0).start());

        // Integer division gives the index; scale to 0 decimal places
        int idx = price.subtract(gridStart)
                       .divide(bucketSize, 0, RoundingMode.FLOOR)
                       .intValue();

        // Clamp to valid range — handles out-of-range prices gracefully
        return Math.max(0, Math.min(buckets.size() - 1, idx));
    }

    // ── Private ────────────────────────────────────────────────────────────────

    /**
     * Largest multiple of step that is ≤ value.
     * e.g. floorTo(412.5, 10) = 410
     */
    private BigDecimal floorTo(BigDecimal value, BigDecimal step) {
        BigDecimal quotient = value.divide(step, 0, RoundingMode.FLOOR);
        return quotient.multiply(step).stripTrailingZeros();
    }
}
