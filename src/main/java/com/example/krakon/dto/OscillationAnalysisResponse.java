package com.example.krakon.dto;

import java.util.List;

/**
 * Full response for a grid oscillation analysis run against live Upstox data.
 */
public record OscillationAnalysisResponse(

        // ── Instrument identity ────────────────────────────────────────────────
        String instrumentKey,    // e.g. "NSE_EQ|INE669E01016"
        String tradingSymbol,    // e.g. "IDEA"
        String instrumentName,   // e.g. "VODAFONE IDEA LIMITED"

        // ── Request context ────────────────────────────────────────────────────
        String candleInterval,   // e.g. "1minute", "30minute", "day"
        int    daysAnalysed,
        String fromDate,         // "YYYY-MM-DD"
        String toDate,           // "YYYY-MM-DD"
        double bucketSize,       // price width of each grid level

        // ── Price range summary ────────────────────────────────────────────────
        int    totalCandles,
        double priceMin,         // lowest low across all candles
        double priceMax,         // highest high across all candles
        double priceRange,       // priceMax - priceMin
        int    totalBuckets,

        // ── Highlights ─────────────────────────────────────────────────────────
        String mostOscillatedBucket,
        int    mostOscillatedCount,
        String leastOscillatedBucket,
        int    leastOscillatedCount,

        // ── Per-bucket detail ──────────────────────────────────────────────────
        List<OscillationBucketResult> buckets,

        // ── Pair analysis ──────────────────────────────────────────────────────
        List<OscillationPairResult> topPairs,

        // ── Sequence stats ─────────────────────────────────────────────────────
        int    compressedSequenceLength,
        double compressionRatioPct
) {}
