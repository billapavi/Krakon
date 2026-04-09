package com.example.krakon.analysis;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Core analysis engine: maps candles to price buckets and counts oscillations.
 *
 * ══════════════════════════════════════════════════════════════════════════════
 *  OSCILLATION COUNTING — HOW IT WORKS
 * ══════════════════════════════════════════════════════════════════════════════
 *
 * Step 1 — Dominant bucket assignment
 *   Each candle is assigned to exactly one bucket using its MIDPOINT
 *   ((high + low) / 2).  Midpoint is used instead of close because it
 *   represents the centre of the candle's actual range, reducing noise from
 *   candles that spike briefly into an adjacent bucket.
 *
 * Step 2 — Build dominant-bucket sequence
 *   Raw sequence (one integer per candle, chronological):
 *     [1, 1, 1, 2, 2, 1, 1, 2, 3, 2, 1]
 *
 * Step 3 — Compress consecutive duplicates
 *   Consecutive candles in the same bucket are collapsed into one entry:
 *     [1, 2, 1, 2, 3, 2, 1]
 *   This focuses analysis on genuine TRANSITIONS between buckets, not on
 *   how many candles happened to close in the same zone.
 *
 * Step 4 — Sliding window of size 3 for A→B→A detection
 *   Scan compressed[i], compressed[i+1], compressed[i+2] for every i:
 *   If compressed[i] == compressed[i+2]  →  A→B→A pattern found.
 *     • Increment oscillationCount for bucket A.
 *     • Record pair (A, B) for pair statistics.
 *
 *   Example with [1, 2, 1, 2, 3, 2, 1]:
 *     i=0: (1,2,1) → A=1, B=2  → osc[1]++, pair(1,2)++
 *     i=1: (2,1,2) → A=2, B=1  → osc[2]++, pair(1,2)++
 *     i=2: (1,2,3) → no match
 *     i=3: (2,3,2) → A=2, B=3  → osc[2]++, pair(2,3)++
 *     i=4: (3,2,1) → no match
 *   Result: osc[1]=1, osc[2]=2, pair(1,2)=2, pair(2,3)=1
 *
 * ── Why does this count correctly? ───────────────────────────────────────────
 *   Sequence: A B A B A  →  compressed: [A, B, A, B, A]
 *     i=0: A→B→A  osc[A]++        → osc[A]=1
 *     i=1: B→A→B  osc[B]++        → osc[B]=1
 *     i=2: A→B→A  osc[A]++        → osc[A]=2
 *   Total: osc[A]=2, osc[B]=1 — reflects 2 returns to A, 1 return to B.
 *
 * ── Pair counting ─────────────────────────────────────────────────────────────
 *   Each A→B→A or B→A→B triplet increments the pair (min(A,B), max(A,B)) counter.
 *   This tells you total back-and-forth moves between any two adjacent zones.
 *   In the example above: pair(A,B) = 3 (every triplet involved this pair).
 *
 * TODO (Upstox integration): Swap the candle list parameter for a call to:
 *   UpstoxMarketDataService.getHistoricalCandles(instrumentKey, interval, from, to)
 *   Convert List<CandleData> → List<Candle> via BigDecimal.valueOf(cd.close()), etc.
 */
public class OscillationAnalyzer {

    private final BucketBuilder bucketBuilder;

    public OscillationAnalyzer(BucketBuilder bucketBuilder) {
        this.bucketBuilder = bucketBuilder;
    }

    /**
     * Run the full oscillation analysis.
     *
     * @param candles candles sorted chronologically (oldest first)
     * @param buckets bucket definitions from BucketBuilder.build()
     * @return AnalysisResult containing per-bucket stats and pair oscillation counts
     */
    public AnalysisResult analyze(List<Candle> candles, List<Bucket> buckets) {
        if (candles.isEmpty() || buckets.isEmpty()) {
            return new AnalysisResult(List.of(), Map.of(), 0, 0);
        }

        // Initialise one BucketStats per bucket
        BucketStats[] stats = new BucketStats[buckets.size()];
        for (int i = 0; i < buckets.size(); i++) {
            stats[i] = new BucketStats(buckets.get(i));
        }

        // ── Step 1 & 2: Per-candle pass ───────────────────────────────────────
        // Build the raw dominant-bucket sequence and accumulate touch/overlap counts.
        int[] rawSequence = new int[candles.size()];

        for (int ci = 0; ci < candles.size(); ci++) {
            Candle candle = candles.get(ci);

            // Dominant bucket: assigned by candle midpoint
            BigDecimal midpoint = candle.midpoint();
            int domIdx = bucketBuilder.findBucketIndex(midpoint, buckets);
            rawSequence[ci] = domIdx;

            stats[domIdx].incrementCandleCount();

            // Count touches across ALL buckets (a candle can touch multiple)
            int touchedCount = 0;
            List<Integer> touchedIdxs = new ArrayList<>();
            for (Bucket b : buckets) {
                if (b.touches(candle)) {
                    stats[b.index()].incrementTouchCount();
                    touchedIdxs.add(b.index());
                    touchedCount++;
                }
            }

            // If candle touched more than one bucket → it spans a boundary → overlap
            if (touchedCount > 1) {
                for (int ti : touchedIdxs) {
                    stats[ti].incrementOverlapCount();
                }
            }
        }

        // ── Step 3: Compress consecutive duplicates ───────────────────────────
        List<Integer> compressed = compress(rawSequence);

        // ── Step 4: Entry / revisit counting from compressed sequence ─────────
        // (We use the compressed sequence so rapid same-bucket candles count once)
        int prevIdx = -1;
        for (int idx : compressed) {
            if (idx != prevIdx) {
                stats[idx].incrementEntryCount();
            }
            prevIdx = idx;
        }
        for (BucketStats s : stats) {
            s.computeRevisitCount();
        }

        // ── Step 5: A→B→A oscillation detection (sliding window of 3) ─────────
        // Pair key format: "smallerIdx_largerIdx" for canonical ordering
        Map<String, Integer> pairCounts = new HashMap<>();

        for (int i = 0; i <= compressed.size() - 3; i++) {
            int a = compressed.get(i);
            int b = compressed.get(i + 1);
            int c = compressed.get(i + 2);

            if (a == c) {
                // Pattern A→B→A detected
                stats[a].addOscillations(1);

                String pairKey = Math.min(a, b) + "_" + Math.max(a, b);
                pairCounts.merge(pairKey, 1, Integer::sum);
            }
        }

        // ── Step 6: Convert pair keys to readable labels ──────────────────────
        Map<String, Integer> labeledPairs = new HashMap<>();
        for (Map.Entry<String, Integer> e : pairCounts.entrySet()) {
            String[] parts  = e.getKey().split("_", 2);
            int i1          = Integer.parseInt(parts[0]);
            int i2          = Integer.parseInt(parts[1]);
            String label    = buckets.get(i1).label() + " <-> " + buckets.get(i2).label();
            labeledPairs.put(label, e.getValue());
        }

        return new AnalysisResult(
                Arrays.asList(stats),   // preserves bucket order
                labeledPairs,
                compressed.size(),
                candles.size()
        );
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    /**
     * Compress consecutive duplicates from an int array.
     * [1, 1, 2, 2, 1, 3, 3, 3, 1] → [1, 2, 1, 3, 1]
     */
    private List<Integer> compress(int[] sequence) {
        List<Integer> result = new ArrayList<>();
        int prev = Integer.MIN_VALUE;
        for (int val : sequence) {
            if (val != prev) {
                result.add(val);
                prev = val;
            }
        }
        return result;
    }

    // ── Result container ───────────────────────────────────────────────────────

    /**
     * Holds all outputs of a completed oscillation analysis.
     *
     * @param stats                   per-bucket statistics in bucket order
     * @param pairOscillations        back-and-forth count per adjacent bucket pair
     * @param compressedSequenceLength length of the de-duplicated bucket sequence
     * @param totalCandles            total candles analysed
     */
    public record AnalysisResult(
            List<BucketStats> stats,
            Map<String, Integer> pairOscillations,
            int compressedSequenceLength,
            int totalCandles
    ) {}
}
