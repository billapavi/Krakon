package com.example.krakon.analysis;

/**
 * Mutable statistics accumulator for a single price bucket.
 * Populated by OscillationAnalyzer during the analysis pass.
 */
public class BucketStats {

    private final Bucket bucket;

    /**
     * Candles that physically touched this bucket (any overlap with [start, end)).
     * Condition: candle.high >= start AND candle.low < end
     * A single candle can contribute touch counts to multiple buckets.
     */
    private int touchCount;

    /**
     * Candles that touched this bucket AND also touched at least one other bucket.
     * i.e., the candle's high-low range crossed a bucket boundary.
     * Example: a candle spanning 415-425 touches both 410-420 and 420-430.
     */
    private int overlapCount;

    /**
     * Number of times the compressed dominant-bucket sequence entered this bucket.
     * Counts the first candle + every transition from a different bucket.
     * Entry does NOT increment when consecutive candles stay in the same bucket.
     */
    private int entryCount;

    /**
     * Number of times price returned to this bucket after having left.
     * Computed as max(0, entryCount - 1) — the first entry is not a revisit.
     */
    private int revisitCount;

    /**
     * Number of A→B→A oscillation patterns in the compressed sequence where A = this bucket.
     * Detected by a sliding window of size 3 over the compressed sequence.
     * One pattern = one oscillation (price left and came back).
     */
    private int oscillationCount;

    /**
     * Number of candles whose dominant bucket (assigned via midpoint) is this bucket.
     */
    private int candleCount;

    public BucketStats(Bucket bucket) {
        this.bucket = bucket;
    }

    // ── Accessors ──────────────────────────────────────────────────────────────

    public Bucket getBucket()          { return bucket; }
    public int getTouchCount()         { return touchCount; }
    public int getOverlapCount()       { return overlapCount; }
    public int getEntryCount()         { return entryCount; }
    public int getRevisitCount()       { return revisitCount; }
    public int getOscillationCount()   { return oscillationCount; }
    public int getCandleCount()        { return candleCount; }

    // ── Mutators ───────────────────────────────────────────────────────────────

    public void incrementTouchCount()   { touchCount++; }
    public void incrementOverlapCount() { overlapCount++; }
    public void incrementEntryCount()   { entryCount++; }
    public void incrementCandleCount()  { candleCount++; }
    public void addOscillations(int n)  { oscillationCount += n; }

    /** Called once after all entries are counted. Computes revisit = entryCount - 1. */
    public void computeRevisitCount() {
        revisitCount = Math.max(0, entryCount - 1);
    }

    /**
     * Classifies this bucket's activity level relative to the most-active bucket.
     *
     *   HIGH   : oscillationCount >= 66% of max
     *   MEDIUM : oscillationCount >= 33% of max
     *   LOW    : oscillationCount > 0
     *   NONE   : no oscillations detected
     */
    public String classify(int maxOscillations) {
        if (maxOscillations == 0 || oscillationCount == 0) return "NONE";
        double ratio = (double) oscillationCount / maxOscillations;
        if (ratio >= 0.66) return "HIGH";
        if (ratio >= 0.33) return "MEDIUM";
        return "LOW";
    }
}
