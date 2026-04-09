package com.example.krakon.dto;

/**
 * Per-bucket statistics returned by the oscillation analysis REST endpoint.
 */
public record OscillationBucketResult(
        int    index,
        String label,          // e.g. "420-430"
        double bucketStart,
        double bucketEnd,
        int    touchCount,     // candles that physically touched this bucket (any overlap)
        int    overlapCount,   // candles spanning this bucket AND at least one neighbour
        int    entryCount,     // distinct entries into this bucket (compressed sequence)
        int    revisitCount,   // entryCount - 1 (returns after leaving)
        int    oscillationCount, // A→B→A patterns where A = this bucket
        int    candleCount,    // candles whose dominant bucket (by midpoint) is this bucket
        double pctOfCandles,   // candleCount / totalCandles * 100
        String activity        // HIGH / MEDIUM / LOW / NONE
) {}
