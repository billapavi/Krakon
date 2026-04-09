package com.example.krakon.analysis;

import java.math.BigDecimal;
import java.util.List;

/**
 * Standalone console entry point for grid oscillation analysis.
 *
 * ── Running from IDE ──────────────────────────────────────────────────────────
 *   Right-click → Run 'GridAnalysisMain.main()'
 *   Edit the CONFIG section below to set your parameters.
 *
 * ── Running from command line ─────────────────────────────────────────────────
 *   java -cp <path-to-jar-or-classes> com.example.krakon.analysis.GridAnalysisMain \
 *       <csvPath> <symbol> <interval> <days> <bucketSize>
 *
 *   Example:
 *   java -cp target/krakon-0.0.1-SNAPSHOT.jar \
 *       com.example.krakon.analysis.GridAnalysisMain \
 *       data/IDEA_1min.csv IDEA 1min 10 10
 *
 * ── This class is intentionally Spring-free ───────────────────────────────────
 *   All analysis classes (CsvLoader, BucketBuilder, OscillationAnalyzer,
 *   ReportPrinter) are plain Java — no Spring context needed.
 *   You can run this alongside the Spring Boot app without conflict.
 *
 * ── TODO: Upstox live-data integration ───────────────────────────────────────
 *   To switch from CSV to live Upstox data:
 *   1. Wire in UpstoxMarketDataService (already exists in this project).
 *   2. Call: List<CandleData> raw = marketDataService.getHistoricalCandles(
 *               instrumentKey, candleInterval, fromDate, toDate);
 *   3. Convert to Candle list:
 *        List<Candle> candles = raw.stream().map(cd -> new Candle(
 *            LocalDateTime.parse(cd.timestamp(), DateTimeFormatter.ISO_DATE_TIME),
 *            BigDecimal.valueOf(cd.open()),
 *            BigDecimal.valueOf(cd.high()),
 *            BigDecimal.valueOf(cd.low()),
 *            BigDecimal.valueOf(cd.close()),
 *            cd.volume()
 *        )).sorted(...).toList();
 *   4. Pass the candles list directly to the analysis pipeline below.
 *
 *   The instrument key format for Upstox is: "NSE_EQ|<ISIN>"
 *   e.g. IDEA = "NSE_EQ|INE669E01016"
 */
public class GridAnalysisMain {

    // ══════════════════════════════════════════════════════════════════════════
    //  CONFIG — edit these defaults when running from the IDE
    // ══════════════════════════════════════════════════════════════════════════
    private static final String DEFAULT_CSV_PATH    = "src/main/resources/sample_ohlc.csv";
    private static final String DEFAULT_SYMBOL      = "IDEA";
    private static final String DEFAULT_INTERVAL    = "1min";
    private static final int    DEFAULT_DAYS        = 10;
    private static final String DEFAULT_BUCKET_SIZE = "10";
    // ══════════════════════════════════════════════════════════════════════════

    public static void main(String[] args) throws Exception {

        // ── Parse arguments (or fall back to defaults above) ──────────────────
        String    csvPath    = arg(args, 0, DEFAULT_CSV_PATH);
        String    symbol     = arg(args, 1, DEFAULT_SYMBOL);
        String    interval   = arg(args, 2, DEFAULT_INTERVAL);
        int       days       = intArg(args, 3, DEFAULT_DAYS);
        BigDecimal bucketSize = new BigDecimal(arg(args, 4, DEFAULT_BUCKET_SIZE));

        // ── Startup banner ────────────────────────────────────────────────────
        String bar = "=".repeat(72);
        System.out.println(bar);
        System.out.println("  Grid Strategy Oscillation Analyzer");
        System.out.println(bar);
        System.out.printf("  CSV file   : %s%n", csvPath);
        System.out.printf("  Symbol     : %s%n", symbol);
        System.out.printf("  Interval   : %s%n", interval);
        System.out.printf("  Days       : %d%n", days);
        System.out.printf("  Bucket pts : %s%n", bucketSize.toPlainString());
        System.out.println(bar);

        // ── Validate ──────────────────────────────────────────────────────────
        if (days <= 0) {
            die("days must be > 0, got: " + days);
        }
        if (bucketSize.compareTo(BigDecimal.ZERO) <= 0) {
            die("bucket size must be > 0, got: " + bucketSize);
        }

        // ── Load CSV ──────────────────────────────────────────────────────────
        System.out.println("\n[1/4] Loading CSV data...");
        CsvLoader loader  = new CsvLoader();
        List<Candle> candles = loader.load(csvPath, days);

        if (candles.isEmpty()) {
            die("No valid candles loaded from: " + csvPath
                    + "\n  Check that the file exists and has the correct format.");
        }
        System.out.printf("      Loaded %d candles across the most-recent %d trading day(s).%n",
                candles.size(), days);

        // ── Find price range ──────────────────────────────────────────────────
        System.out.println("[2/4] Computing price range...");
        BigDecimal minPrice = candles.stream()
                .map(Candle::low)
                .min(BigDecimal::compareTo)
                .orElseThrow();
        BigDecimal maxPrice = candles.stream()
                .map(Candle::high)
                .max(BigDecimal::compareTo)
                .orElseThrow();
        BigDecimal range    = maxPrice.subtract(minPrice);

        System.out.printf("      Min low  : %s%n", minPrice.toPlainString());
        System.out.printf("      Max high : %s%n", maxPrice.toPlainString());
        System.out.printf("      Range    : %s points%n", range.toPlainString());

        if (bucketSize.compareTo(range) >= 0) {
            System.err.printf("  [WARN] Bucket size (%s) ≥ price range (%s). " +
                    "Only one or two buckets will be created.%n",
                    bucketSize.toPlainString(), range.toPlainString());
        }

        // ── Build buckets ─────────────────────────────────────────────────────
        System.out.println("[3/4] Building price buckets...");
        BucketBuilder builder = new BucketBuilder();
        List<Bucket>  buckets = builder.build(minPrice, maxPrice, bucketSize);
        System.out.printf("      Created %d bucket(s) of %s pts each.%n",
                buckets.size(), bucketSize.toPlainString());

        // ── Run analysis ──────────────────────────────────────────────────────
        System.out.println("[4/4] Analysing oscillations...");
        OscillationAnalyzer analyzer = new OscillationAnalyzer(builder);
        OscillationAnalyzer.AnalysisResult result = analyzer.analyze(candles, buckets);

        // ── Print report ──────────────────────────────────────────────────────
        ReportPrinter printer = new ReportPrinter();
        printer.print(symbol, interval, days, minPrice, maxPrice, bucketSize, candles, result);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static String arg(String[] args, int i, String def) {
        return (args != null && i < args.length && !args[i].isBlank()) ? args[i] : def;
    }

    private static int intArg(String[] args, int i, int def) {
        try {
            return (args != null && i < args.length) ? Integer.parseInt(args[i]) : def;
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static void die(String msg) {
        System.err.println("[ERROR] " + msg);
        System.exit(1);
    }
}
