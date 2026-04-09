package com.example.krakon.controller;

import com.example.krakon.dto.OscillationAnalysisResponse;
import com.example.krakon.dto.OscillationPairResult;
import com.example.krakon.service.OscillationAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for grid oscillation analysis using live Upstox candle data.
 *
 * ── Two ways to identify a stock ──────────────────────────────────────────
 *
 * Option A — trading symbol (easiest):
 *   Pass ?symbol=IDEA   and the instrument key is resolved automatically.
 *
 * Option B — raw instrument key:
 *   Pass ?instrument=NSE_EQ|INE669E01016   (no name lookup needed, but you
 *   can optionally add &name=IDEA to show the display name in the response).
 *
 * If both are supplied, symbol takes priority.
 *
 * ── Common symbols ─────────────────────────────────────────────────────────
 *   IDEA, SBIN, RELIANCE, INFY, TCS, HDFCBANK, ICICIBANK, WIPRO, AXISBANK
 *
 * ── Interval values ────────────────────────────────────────────────────────
 *   1minute, 30minute, day, week, month
 */
@RestController
@RequestMapping("/api/v1/oscillation")
@RequiredArgsConstructor
public class OscillationController {

    private final OscillationAnalysisService oscillationAnalysisService;

    /**
     * Full grid oscillation analysis.
     *
     * Pass EITHER ?symbol=IDEA  OR  ?instrument=NSE_EQ|INE669E01016
     * If both are given, symbol takes priority.
     *
     * Examples:
     *   # Simplest — just pass the symbol
     *   GET /api/v1/oscillation/analyze?symbol=IDEA&days=10&bucketSize=1&candleInterval=1minute
     *   GET /api/v1/oscillation/analyze?symbol=SBIN&days=5&bucketSize=2&candleInterval=30minute
     *   GET /api/v1/oscillation/analyze?symbol=RELIANCE&days=10&bucketSize=10&candleInterval=1minute
     *   GET /api/v1/oscillation/analyze?symbol=INFY&days=90&bucketSize=50&candleInterval=day
     *
     *   # Or pass the full instrument key
     *   GET /api/v1/oscillation/analyze?instrument=NSE_EQ|INE669E01016&name=IDEA&days=10&bucketSize=1&candleInterval=1minute
     *
     * @param symbol         trading symbol  e.g. IDEA  (preferred — auto-resolves key)
     * @param instrument     raw instrument key  e.g. NSE_EQ|INE669E01016  (alternative)
     * @param name           display name hint when using instrument key  (optional)
     * @param days           lookback in calendar days  (default 10)
     * @param bucketSize     price width of each grid zone in points  (default 10)
     * @param candleInterval Upstox candle interval  (default 1minute)
     */
    @GetMapping("/analyze")
    public ResponseEntity<OscillationAnalysisResponse> analyze(
            @RequestParam(required = false)         String symbol,
            @RequestParam(required = false)         String instrument,
            @RequestParam(required = false)         String name,
            @RequestParam(defaultValue = "10")      int    days,
            @RequestParam(defaultValue = "10")      double bucketSize,
            @RequestParam(defaultValue = "1minute") String candleInterval) {

        OscillationAnalysisResponse response;

        if (symbol != null && !symbol.isBlank()) {
            // Preferred path: resolve instrument key from symbol automatically
            response = oscillationAnalysisService.analyzeBySymbol(symbol, candleInterval, days, bucketSize);
        } else if (instrument != null && !instrument.isBlank()) {
            // Fallback: user provided the raw key directly
            response = oscillationAnalysisService.analyze(instrument, candleInterval, days, bucketSize, name);
        } else {
            throw new IllegalArgumentException("Provide either 'symbol' (e.g. IDEA) or 'instrument' (e.g. NSE_EQ|INE669E01016)");
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Lightweight summary — highlights and top pairs only, no per-bucket detail.
     *
     * Examples:
     *   GET /api/v1/oscillation/summary?symbol=IDEA&days=10&bucketSize=1&candleInterval=1minute
     *   GET /api/v1/oscillation/summary?symbol=SBIN&days=5&bucketSize=2&candleInterval=30minute
     */
    @GetMapping("/summary")
    public ResponseEntity<?> summary(
            @RequestParam(required = false)         String symbol,
            @RequestParam(required = false)         String instrument,
            @RequestParam(required = false)         String name,
            @RequestParam(defaultValue = "10")      int    days,
            @RequestParam(defaultValue = "10")      double bucketSize,
            @RequestParam(defaultValue = "1minute") String candleInterval) {

        OscillationAnalysisResponse full;

        if (symbol != null && !symbol.isBlank()) {
            full = oscillationAnalysisService.analyzeBySymbol(symbol, candleInterval, days, bucketSize);
        } else if (instrument != null && !instrument.isBlank()) {
            full = oscillationAnalysisService.analyze(instrument, candleInterval, days, bucketSize, name);
        } else {
            throw new IllegalArgumentException("Provide either 'symbol' or 'instrument'");
        }

        record SummaryView(
                String instrumentKey,
                String tradingSymbol,
                String instrumentName,
                String candleInterval,
                int    daysAnalysed,
                String fromDate,
                String toDate,
                double bucketSize,
                int    totalCandles,
                double priceMin,
                double priceMax,
                double priceRange,
                int    totalBuckets,
                String mostOscillatedBucket,
                int    mostOscillatedCount,
                String leastOscillatedBucket,
                int    leastOscillatedCount,
                List<OscillationPairResult> topPairs
        ) {}

        return ResponseEntity.ok(new SummaryView(
                full.instrumentKey(),
                full.tradingSymbol(),
                full.instrumentName(),
                full.candleInterval(),
                full.daysAnalysed(),
                full.fromDate(),
                full.toDate(),
                full.bucketSize(),
                full.totalCandles(),
                full.priceMin(),
                full.priceMax(),
                full.priceRange(),
                full.totalBuckets(),
                full.mostOscillatedBucket(),
                full.mostOscillatedCount(),
                full.leastOscillatedBucket(),
                full.leastOscillatedCount(),
                full.topPairs()
        ));
    }
}
