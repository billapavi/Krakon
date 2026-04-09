package com.example.krakon.controller;

import com.example.krakon.dto.GridStrategyResponse;
import com.example.krakon.service.GridStrategyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoint for grid strategy oscillation analysis.
 */
@RestController
@RequestMapping("/api/v1/strategy")
@RequiredArgsConstructor
public class GridStrategyController {

    private final GridStrategyService gridStrategyService;

    /**
     * Analyse how many times price oscillated across grid levels for a given instrument.
     *
     * GET /api/v1/strategy/grid
     *   ?instrument=NSE_EQ|INE669E01016
     *   &days=10
     *   &interval=5
     *   &candleInterval=day
     *
     * @param instrument     Upstox instrument token (e.g. NSE_EQ|INE669E01016)
     * @param days           lookback window in calendar days from today (default 10)
     * @param interval       grid level width in price units (e.g. 5.0)
     * @param candleInterval candle granularity: day | 30minute | 1minute (default day)
     */
    @GetMapping("/grid")
    public ResponseEntity<GridStrategyResponse> analyzeGrid(
            @RequestParam String instrument,
            @RequestParam(defaultValue = "10") int days,
            @RequestParam double interval,
            @RequestParam(defaultValue = "day") String candleInterval) {
        return ResponseEntity.ok(
                gridStrategyService.analyze(instrument, days, interval, candleInterval));
    }
}
