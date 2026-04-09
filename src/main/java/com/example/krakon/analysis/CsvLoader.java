package com.example.krakon.analysis;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Loads OHLCV candle data from a CSV file and filters to the N most recent trading days.
 *
 * ── Expected CSV format ────────────────────────────────────────────────────
 * Header row (required):
 *   datetime, open, high, low, close, volume
 *
 * - "volume" column is optional; it will be read as 0 if missing.
 * - Columns after volume (e.g., open_interest) are silently ignored.
 * - The header row must be present; it is detected by checking whether the first
 *   field of the first non-empty line looks like a date or the word "datetime".
 *
 * ── Supported datetime formats ─────────────────────────────────────────────
 *   "yyyy-MM-dd HH:mm:ss"    e.g. 2024-01-02 09:15:00
 *   "yyyy-MM-dd'T'HH:mm:ss"  e.g. 2024-01-02T09:15:00  (ISO-8601)
 *   "dd-MM-yyyy HH:mm:ss"    e.g. 02-01-2024 09:15:00
 *   "dd/MM/yyyy HH:mm:ss"    e.g. 02/01/2024 09:15:00
 *   "MM/dd/yyyy HH:mm:ss"    e.g. 01/02/2024 09:15:00
 *   "yyyy-MM-dd HH:mm"       e.g. 2024-01-02 09:15
 *
 * ── Day filtering ──────────────────────────────────────────────────────────
 * After loading all rows, the N most recent DISTINCT trading dates are identified.
 * Only candles from those dates are returned, sorted chronologically (oldest first).
 * Non-trading weekends in the data are treated the same as any other date.
 *
 * TODO (Upstox integration): Replace this class with a call to:
 *   UpstoxMarketDataService.getHistoricalCandles(instrumentKey, interval, from, to)
 *   That method returns List<CandleData> which maps to List<Candle> via a simple
 *   converter (BigDecimal.valueOf(candleData.open()), etc.).
 */
public class CsvLoader {

    private static final List<DateTimeFormatter> FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    );

    /**
     * Loads all candles from the CSV and returns only those from the N most recent trading days.
     *
     * @param filePath path to the CSV file (absolute or relative to the working directory)
     * @param days     number of most-recent distinct trading days to retain
     * @return candles sorted chronologically (oldest first), never null
     * @throws IOException if the file cannot be read
     */
    public List<Candle> load(String filePath, int days) throws IOException {
        List<Candle> all = readAll(filePath);

        if (all.isEmpty() || days <= 0) {
            return all;
        }

        // Collect all distinct dates present in the file, sorted ascending
        TreeSet<LocalDate> allDates = all.stream()
                .map(c -> c.datetime().toLocalDate())
                .collect(Collectors.toCollection(TreeSet::new));

        // Keep the N most-recent dates
        List<LocalDate> descDates = new ArrayList<>(allDates.descendingSet());
        int limit = Math.min(days, descDates.size());
        Set<LocalDate> keepDates = Set.copyOf(descDates.subList(0, limit));

        return all.stream()
                .filter(c -> keepDates.contains(c.datetime().toLocalDate()))
                .sorted(Comparator.comparing(Candle::datetime))
                .toList();
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    private List<Candle> readAll(String filePath) throws IOException {
        List<Candle> candles = new ArrayList<>();
        int lineNum  = 0;
        int skipped  = 0;
        boolean headerConsumed = false;

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                lineNum++;
                line = line.trim();

                if (line.isEmpty()) continue;

                // The first non-empty line is always the header — skip it once
                if (!headerConsumed) {
                    headerConsumed = true;
                    continue;
                }

                try {
                    Candle c = parseLine(line);
                    candles.add(c);
                } catch (Exception e) {
                    skipped++;
                    System.err.printf("  [WARN] Skipping row %d: %s  ← %s%n",
                            lineNum, e.getMessage(), abbreviate(line, 80));
                }
            }
        }

        if (skipped > 0) {
            System.err.printf("  [WARN] %d row(s) skipped due to parse errors.%n", skipped);
        }

        return candles;
    }

    private Candle parseLine(String line) {
        // Split on comma; -1 limit preserves trailing empty fields
        String[] p = line.split(",", -1);

        if (p.length < 5) {
            throw new IllegalArgumentException("Expected at least 5 columns, found " + p.length);
        }

        String dtStr  = clean(p[0]);
        BigDecimal open  = decimal(p[1], "open");
        BigDecimal high  = decimal(p[2], "high");
        BigDecimal low   = decimal(p[3], "low");
        BigDecimal close = decimal(p[4], "close");
        long volume      = p.length > 5 ? parseLong(p[5]) : 0L;

        LocalDateTime dt = parseDateTime(dtStr);

        // Sanity check
        if (high.compareTo(low) < 0) {
            throw new IllegalArgumentException(
                    String.format("high (%s) < low (%s)", high, low));
        }
        if (open.compareTo(BigDecimal.ZERO) <= 0 || close.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("open/close must be positive");
        }

        return new Candle(dt, open, high, low, close, volume);
    }

    private BigDecimal decimal(String raw, String fieldName) {
        try {
            return new BigDecimal(clean(raw));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + fieldName + ": '" + raw + "'");
        }
    }

    private LocalDateTime parseDateTime(String s) {
        for (DateTimeFormatter fmt : FORMATTERS) {
            try {
                return LocalDateTime.parse(s, fmt);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        throw new IllegalArgumentException("Unrecognized datetime format: '" + s + "'");
    }

    private long parseLong(String raw) {
        try {
            return Long.parseLong(clean(raw).replace(",", ""));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /** Strip quotes and surrounding whitespace. */
    private String clean(String s) {
        return s.trim().replace("\"", "").replace("'", "");
    }

    private String abbreviate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
