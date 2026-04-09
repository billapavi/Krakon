package com.example.krakon.service;

import com.example.krakon.analysis.*;
import com.example.krakon.dto.CandleData;
import com.example.krakon.dto.NseInstrumentDto;
import com.example.krakon.dto.OscillationAnalysisResponse;
import com.example.krakon.dto.OscillationBucketResult;
import com.example.krakon.dto.OscillationPairResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Spring service that wires the Upstox market-data feed into the
 * grid oscillation analysis engine.
 *
 * Two entry points:
 *  • analyzeBySymbol()  — user passes "IDEA", key is resolved automatically
 *  • analyze()          — user passes the full instrument key directly
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OscillationAnalysisService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final UpstoxMarketDataService marketDataService;
    private final NseInstrumentService    nseInstrumentService;

    // ── Public entry points ────────────────────────────────────────────────────

    /**
     * Resolve instrument key from trading symbol, then run analysis.
     * User only needs to know the symbol e.g. "IDEA", "SBIN", "RELIANCE".
     */
    public OscillationAnalysisResponse analyzeBySymbol(String symbol,
                                                        String candleInterval,
                                                        int    days,
                                                        double bucketSize) {
        NseInstrumentDto instrument = resolveBySymbol(symbol);
        return runAnalysis(
                instrument.instrumentKey(),
                instrument.tradingSymbol(),
                instrument.name() != null ? instrument.name() : instrument.tradingSymbol(),
                candleInterval, days, bucketSize
        );
    }

    /**
     * Run analysis with an explicit instrument key.
     * Optionally pass nameHint (e.g. "SBIN") to resolve the display name.
     */
    public OscillationAnalysisResponse analyze(String instrumentKey,
                                               String candleInterval,
                                               int    days,
                                               double bucketSize,
                                               String nameHint) {
        String tradingSymbol  = instrumentKey;
        String instrumentName = instrumentKey;

        if (nameHint != null && !nameHint.isBlank()) {
            try {
                NseInstrumentDto match = resolveBySymbol(nameHint.trim());
                tradingSymbol  = match.tradingSymbol();
                instrumentName = match.name() != null ? match.name() : match.tradingSymbol();
            } catch (Exception e) {
                log.warn("Name resolution failed for '{}': {} — using fallback.", nameHint, e.getMessage());
                tradingSymbol  = nameHint.toUpperCase();
                instrumentName = nameHint.toUpperCase();
            }
        }

        return runAnalysis(instrumentKey, tradingSymbol, instrumentName, candleInterval, days, bucketSize);
    }

    // ── Core analysis ──────────────────────────────────────────────────────────

    private OscillationAnalysisResponse runAnalysis(String instrumentKey,
                                                     String tradingSymbol,
                                                     String instrumentName,
                                                     String candleInterval,
                                                     int    days,
                                                     double bucketSize) {
        if (days <= 0)       throw new IllegalArgumentException("days must be > 0");
        if (bucketSize <= 0) throw new IllegalArgumentException("bucketSize must be > 0");

        LocalDate toDate   = LocalDate.now();
        LocalDate fromDate = toDate.minusDays(days);
        String from = fromDate.format(DATE_FMT);
        String to   = toDate.format(DATE_FMT);

        log.info("Oscillation analysis: {} ({}) interval={} days={} bucket={} [{} → {}]",
                instrumentKey, tradingSymbol, candleInterval, days, bucketSize, from, to);

        // Fetch candles
        List<CandleData> raw = marketDataService.getHistoricalCandles(
                instrumentKey, candleInterval, from, to);

        if (raw.isEmpty()) {
            throw new RuntimeException(
                    "No candle data returned for " + instrumentKey
                    + " [" + from + " → " + to + "]"
                    + " — check the instrument key and that the market was open.");
        }

        // Convert + sort chronologically (Upstox returns most-recent first)
        List<Candle> candles = raw.stream()
                .sorted(Comparator.comparing(CandleData::timestamp))
                .map(OscillationAnalysisService::toCandle)
                .toList();

        log.info("  Loaded {} candles.", candles.size());

        // Price range
        BigDecimal minPrice = candles.stream().map(Candle::low).min(BigDecimal::compareTo).orElseThrow();
        BigDecimal maxPrice = candles.stream().map(Candle::high).max(BigDecimal::compareTo).orElseThrow();

        // Build buckets
        BigDecimal bucketBD  = BigDecimal.valueOf(bucketSize);
        BucketBuilder builder = new BucketBuilder();
        List<Bucket>  buckets = builder.build(minPrice, maxPrice, bucketBD);

        log.info("  Price range: {} – {}  →  {} buckets of {} pts",
                minPrice.toPlainString(), maxPrice.toPlainString(), buckets.size(), bucketSize);

        // Run oscillation analysis
        OscillationAnalyzer analyzer = new OscillationAnalyzer(builder);
        OscillationAnalyzer.AnalysisResult result = analyzer.analyze(candles, buckets);

        return buildResponse(instrumentKey, tradingSymbol, instrumentName,
                candleInterval, days, from, to,
                bucketSize, minPrice, maxPrice, candles.size(), result);
    }

    // ── Name resolution ────────────────────────────────────────────────────────

    /**
     * Search Upstox instruments by trading symbol. Prefers exact match on tradingSymbol,
     * falls back to first result. Throws if nothing found.
     */
    private NseInstrumentDto resolveBySymbol(String symbol) {
        List<NseInstrumentDto> matches = nseInstrumentService.searchNseInstruments(symbol);

        if (matches.isEmpty()) {
            throw new RuntimeException(
                    "No instrument found for symbol '" + symbol + "'. "
                    + "Try GET /api/v1/upstox/instruments/nse/search?query=" + symbol);
        }

        // Exact trading-symbol match first, then first result
        return matches.stream()
                .filter(d -> symbol.equalsIgnoreCase(d.tradingSymbol()))
                .findFirst()
                .orElse(matches.get(0));
    }

    // ── Converters ─────────────────────────────────────────────────────────────

    private static Candle toCandle(CandleData cd) {
        return new Candle(
                parseTimestamp(cd.timestamp()),
                BigDecimal.valueOf(cd.open()),
                BigDecimal.valueOf(cd.high()),
                BigDecimal.valueOf(cd.low()),
                BigDecimal.valueOf(cd.close()),
                cd.volume()
        );
    }

    private static LocalDateTime parseTimestamp(String ts) {
        try { return OffsetDateTime.parse(ts).toLocalDateTime(); }
        catch (DateTimeParseException ignored) {}
        try { return LocalDateTime.parse(ts); }
        catch (DateTimeParseException ignored) {}
        return LocalDate.parse(ts.substring(0, 10), DATE_FMT).atStartOfDay();
    }

    // ── Response builder ───────────────────────────────────────────────────────

    private OscillationAnalysisResponse buildResponse(
            String instrumentKey, String tradingSymbol, String instrumentName,
            String candleInterval, int days, String from, String to,
            double bucketSize, BigDecimal minPrice, BigDecimal maxPrice,
            int totalCandles, OscillationAnalyzer.AnalysisResult result) {

        List<BucketStats> stats = result.stats();
        int maxOsc = stats.stream().mapToInt(BucketStats::getOscillationCount).max().orElse(0);

        List<OscillationBucketResult> bucketResults = stats.stream()
                .map(s -> {
                    double pct = totalCandles > 0
                            ? (double) s.getCandleCount() / totalCandles * 100.0 : 0.0;
                    return new OscillationBucketResult(
                            s.getBucket().index(),
                            s.getBucket().label(),
                            s.getBucket().start().doubleValue(),
                            s.getBucket().end().doubleValue(),
                            s.getTouchCount(),
                            s.getOverlapCount(),
                            s.getEntryCount(),
                            s.getRevisitCount(),
                            s.getOscillationCount(),
                            s.getCandleCount(),
                            round2(pct),
                            s.classify(maxOsc)
                    );
                })
                .toList();

        BucketStats mostOsc  = stats.stream().max(Comparator.comparingInt(BucketStats::getOscillationCount)).orElse(null);
        BucketStats leastOsc = stats.stream().filter(s -> s.getOscillationCount() > 0)
                                    .min(Comparator.comparingInt(BucketStats::getOscillationCount)).orElse(null);

        List<OscillationPairResult> topPairs = result.pairOscillations().entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> new OscillationPairResult(e.getKey(), e.getValue()))
                .toList();

        double compressionPct = totalCandles > 0
                ? round2((1.0 - (double) result.compressedSequenceLength() / totalCandles) * 100.0) : 0.0;

        return new OscillationAnalysisResponse(
                instrumentKey, tradingSymbol, instrumentName,
                candleInterval, days, from, to, bucketSize,
                totalCandles,
                minPrice.doubleValue(), maxPrice.doubleValue(),
                round2(maxPrice.subtract(minPrice).doubleValue()),
                stats.size(),
                mostOsc  != null ? mostOsc.getBucket().label()   : "N/A",
                mostOsc  != null ? mostOsc.getOscillationCount() : 0,
                leastOsc != null ? leastOsc.getBucket().label()  : "N/A",
                leastOsc != null ? leastOsc.getOscillationCount() : 0,
                bucketResults, topPairs,
                result.compressedSequenceLength(), compressionPct
        );
    }

    private double round2(double val) {
        return BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
