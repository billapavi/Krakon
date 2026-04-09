package com.example.krakon.analysis;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Prints a formatted oscillation analysis report to stdout.
 *
 * Output sections:
 *   A. Summary        — symbol, interval, range, bucket count, top/bottom buckets
 *   B. Bucket table   — per-bucket: touch, entry, revisit, osc, candles, %, activity bar
 *   C. Oscillation    — quick list of buckets with non-zero oscillations
 *   D. Top pairs      — most active back-and-forth bucket pairs
 */
public class ReportPrinter {

    private static final String LINE  = "═".repeat(72);
    private static final String THIN  = "─".repeat(72);
    private static final String SEP   = "─".repeat(45);

    public void print(
            String symbol,
            String interval,
            int days,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal bucketSize,
            List<Candle> candles,
            OscillationAnalyzer.AnalysisResult result) {

        List<BucketStats> stats  = result.stats();
        int totalCandles         = result.totalCandles();

        int maxOsc = stats.stream()
                .mapToInt(BucketStats::getOscillationCount)
                .max().orElse(0);

        // ── A. Summary ─────────────────────────────────────────────────────────
        System.out.println();
        System.out.println(LINE);
        System.out.println("  GRID OSCILLATION ANALYSIS");
        System.out.println(LINE);
        System.out.printf("  %-20s : %s%n",  "Symbol",         symbol);
        System.out.printf("  %-20s : %s%n",  "Interval",       interval);
        System.out.printf("  %-20s : %d%n",  "Days Analysed",  days);
        System.out.printf("  %-20s : %d%n",  "Total Candles",  totalCandles);
        System.out.printf("  %-20s : %s – %s%n", "Price Range",
                fmt(minPrice), fmt(maxPrice));
        System.out.printf("  %-20s : %s points%n", "Bucket Size",  fmt(bucketSize));
        System.out.printf("  %-20s : %d%n",  "Buckets Created", stats.size());

        stats.stream()
                .max(Comparator.comparingInt(BucketStats::getOscillationCount))
                .ifPresent(s -> System.out.printf(
                        "  %-20s : %s  (%d oscillations)%n",
                        "Most Oscillated", s.getBucket().label(), s.getOscillationCount()));

        stats.stream()
                .filter(s -> s.getOscillationCount() > 0)
                .min(Comparator.comparingInt(BucketStats::getOscillationCount))
                .ifPresent(s -> System.out.printf(
                        "  %-20s : %s  (%d oscillations)%n",
                        "Least Oscillated", s.getBucket().label(), s.getOscillationCount()));

        // ── B. Bucket table ────────────────────────────────────────────────────
        System.out.println();
        System.out.println(LINE);
        System.out.println("  BUCKET BREAKDOWN");
        System.out.println(LINE);
        System.out.printf("  %-14s %6s %6s %8s %5s %7s %7s  %-8s  %s%n",
                "Bucket", "Touch", "Entry", "Revisit", "Osc", "Candles", "Pct%",
                "Activity", "Oscillation Bar");
        System.out.println("  " + THIN);

        for (BucketStats s : stats) {
            double pct  = totalCandles > 0
                    ? (double) s.getCandleCount() / totalCandles * 100.0 : 0.0;
            // Visual bar: 1 block per oscillation, capped at 30
            String bar  = "█".repeat(Math.min(30, s.getOscillationCount()));

            System.out.printf("  %-14s %6d %6d %8d %5d %7d %6.1f%%  %-8s  %s%n",
                    s.getBucket().label(),
                    s.getTouchCount(),
                    s.getEntryCount(),
                    s.getRevisitCount(),
                    s.getOscillationCount(),
                    s.getCandleCount(),
                    pct,
                    s.classify(maxOsc),
                    bar);
        }

        // ── C. Oscillation summary ─────────────────────────────────────────────
        System.out.println();
        System.out.println(LINE);
        System.out.println("  OSCILLATION SUMMARY  (A→B→A counted per bucket)");
        System.out.println(LINE);

        boolean anyOsc = false;
        for (BucketStats s : stats) {
            if (s.getOscillationCount() > 0) {
                System.out.printf("  %-14s : %d oscillations%n",
                        s.getBucket().label(), s.getOscillationCount());
                anyOsc = true;
            }
        }
        if (!anyOsc) {
            System.out.println("  (no oscillations detected — try more days or a smaller bucket size)");
        }

        // ── D. Top oscillating pairs ───────────────────────────────────────────
        System.out.println();
        System.out.println(LINE);
        System.out.println("  TOP OSCILLATING BUCKET PAIRS  (back-and-forth moves)");
        System.out.println(LINE);

        if (result.pairOscillations().isEmpty()) {
            System.out.println("  (no pairs detected)");
        } else {
            result.pairOscillations().entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .limit(10)
                    .forEach(e -> System.out.printf("  %-38s : %d back-and-forth moves%n",
                            e.getKey(), e.getValue()));
        }

        // ── Footer ─────────────────────────────────────────────────────────────
        System.out.println();
        System.out.println(THIN);
        System.out.printf("  Compressed sequence : %d transitions  (from %d raw candles)%n",
                result.compressedSequenceLength(), totalCandles);
        System.out.printf("  Compression ratio   : %.1f%%  (higher = more same-bucket consolidation)%n",
                totalCandles > 0
                        ? (1.0 - (double) result.compressedSequenceLength() / totalCandles) * 100.0
                        : 0.0);
        System.out.println(THIN);
        System.out.println();
    }

    /** Format BigDecimal — strip trailing zeros for clean labels. */
    private String fmt(BigDecimal bd) {
        return bd.stripTrailingZeros().toPlainString();
    }
}
